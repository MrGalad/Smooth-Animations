/**
 * smanim_io — Blockbench plugin v1.0.0
 * Import / export .smanim animation scripts for the SmoothAnimations Minecraft mod.
 *
 * Install: Blockbench → File → Plugins → Load Plugin from File → pick this .js
 *
 * Export section modes (single file):
 *
 *   "TP only"  — no section header; all keyframes apply to both TP and FP.
 *                Backward-compatible. Good for animations that don't need
 *                separate FP tuning.
 *
 *   "FP only"  — prefixes the keyframes with  section: fp.
 *                Use this after you've tuned the FP feel: import the original
 *                file, adjust values, then re-export as FP-only and paste the
 *                section: fp block into the combined file.
 *
 *   "Both TP + FP"  — writes  section: tp  then  section: fp  (same keyframes)
 *                     in one file. Import the result back into Blockbench, tune
 *                     the fp section, re-export as FP-only, and merge.
 *                     Or: manually edit the section: fp values in the .smanim
 *                     file (it's plain text) and press F3+T in-game to reload.
 *
 * Import:
 *   - Files with no section headers → one animation (name).
 *   - Files with section: tp        → one animation (name) from the TP section.
 *   - Files with section: fp        → one animation (name_fp) from the FP section.
 *   - Files with both sections      → two animations (name, name_fp).
 */
(function () {
    'use strict';

    const EPSILON   = 0.00005;
    const PEAK_TIME = 0.5;

    function round4(v) { return Math.round(v * 10000) / 10000; }

    function resolveGroupName(uuidOrName) {
        const group = Group.all.find(g => g.uuid === uuidOrName || g.name === uuidOrName);
        return group ? group.name : uuidOrName;
    }

    function bbToMc(name) {
        return name.trim()
            .replace(/\s+/g, '_')
            .replace(/([A-Z])/g, '_$1')
            .toLowerCase()
            .replace(/^_+/, '')
            .replace(/_+/g, '_');
    }

    function mcToBB(name) {
        return name.replace(/_([a-z])/g, (_, c) => c.toUpperCase());
    }

    function sampleChannel(keyframes, time, axis) {
        if (!keyframes || keyframes.length === 0) return 0;
        const sorted = [...keyframes].sort((a, b) => a.time - b.time);
        if (time <= sorted[0].time) return parseFloat(sorted[0].get(axis)) || 0;
        if (time >= sorted[sorted.length - 1].time) return parseFloat(sorted[sorted.length - 1].get(axis)) || 0;
        for (let i = 0; i < sorted.length - 1; i++) {
            if (time >= sorted[i].time && time <= sorted[i + 1].time) {
                const t = (time - sorted[i].time) / (sorted[i + 1].time - sorted[i].time);
                return (parseFloat(sorted[i].get(axis)) || 0) + ((parseFloat(sorted[i + 1].get(axis)) || 0) - (parseFloat(sorted[i].get(axis)) || 0)) * t;
            }
        }
        return 0;
    }

    function collectKeyframeTimes(anim) {
        const s = new Set([0]);
        for (const animator of Object.values(anim.animators))
            for (const ch of ['rotation', 'position'])
                for (const kf of (animator[ch] || []))
                    s.add(round4(kf.time));
        return [...s].sort((a, b) => a - b);
    }

    function evalExpr(str) {
        try {
            const safe = str
                .replace(/\bd0\b/g, '1').replace(/\bd[1-9]\b/g, '0')
                .replace(/\bmin\b/g, 'Math.min').replace(/\bmax\b/g, 'Math.max')
                .replace(/\babs\b/g, 'Math.abs').replace(/\bsin\b/g, 'Math.sin')
                .replace(/\bcos\b/g, 'Math.cos').replace(/\bfloor\b/g, 'Math.floor')
                .replace(/\bceil\b/g, 'Math.ceil').replace(/\bsqrt\b/g, 'Math.sqrt')
                .replace(/\bpow\b/g, 'Math.pow')
                .replace(/\bclamp\b/g, '(function(v,mn,mx){return Math.min(Math.max(v,mn),mx)})');
            return Function('"use strict"; return (' + safe + ')')();
        } catch (_) { return 0; }
    }

    function buildKeyframeLines(anim, times, comments) {
        const lines = [];
        let hasOps = false;

        for (const t of times) {
            const timeLines = [];
            for (const [uuid, animator] of Object.entries(anim.animators)) {
                const groupName = resolveGroupName(uuid);
                const mcBone    = bbToMc(groupName);

                const rx = -sampleChannel(animator.rotation || [], t, 'x');
                const ry = -sampleChannel(animator.rotation || [], t, 'y');
                const rz =  sampleChannel(animator.rotation || [], t, 'z');
                const px = -sampleChannel(animator.position  || [], t, 'x');
                const py = -sampleChannel(animator.position  || [], t, 'y');
                const pz =  sampleChannel(animator.position  || [], t, 'z');

                const ops = [];
                const emit = (bone, ch, val) => {
                    if (Math.abs(val) <= EPSILON) return;
                    ops.push(val < 0
                        ? `${bone}.${ch} -= ${round4(-val)}`
                        : `${bone}.${ch} += ${round4(val)}`);
                };
                emit(mcBone, 'rotX', rx); emit(mcBone, 'rotY', ry); emit(mcBone, 'rotZ', rz);
                emit(mcBone, 'posX', px); emit(mcBone, 'posY', py); emit(mcBone, 'posZ', pz);

                if (ops.length > 0) {
                    if (comments) timeLines.push(`# ${groupName}`);
                    timeLines.push(...ops);
                }
            }
            if (timeLines.length > 0) {
                lines.push(`time: ${round4(t)}`);
                lines.push(...timeLines);
                lines.push('');
                hasOps = true;
            }
        }

        if (!hasOps) lines.push('# No non-zero transforms in this animation');
        return lines;
    }

    function exportSmanim() {
        const anim = Animation.selected;
        if (!anim) {
            Blockbench.showMessageBox({ title: 'Export .smanim', message: 'No animation selected.' });
            return;
        }

        new Dialog({
            id:    'smanim_export_opts',
            title: 'Export .smanim',
            form: {
                block_vanilla: {
                    label: 'blockVanilla',
                    description: 'Zero vanilla bone poses before this script runs.',
                    type: 'checkbox', value: true,
                },
                loop: {
                    label: 'loop',
                    description: 'Loop the ping-pong cycle.',
                    type: 'checkbox', value: anim.loop === 'loop',
                },
                return_ticks: {
                    label: 'returnTicks',
                    description: 'Ticks used to smoothly return to the default Minecraft pose after the animation ends.',
                    type: 'number', value: 5, min: 0, step: 1,
                },
                first_person: {
                    label: 'firstPerson',
                    description: 'Enable first-person arm rendering (preserves rotX; renders off-hand arm).',
                    type: 'checkbox', value: false,
                },
                layer: {
                    label: 'Layer',
                    description: 'Runtime ownership layer used when this .smanim competes with another animation.',
                    type: 'select',
                    options: { locomotion: 'Locomotion', full_body: 'Full body', upper_body: 'Upper body', head: 'Head', item: 'Item', first_person: 'First person', equipment: 'Equipment' },
                    value: 'full_body',
                },
                priority: {
                    label: 'Priority',
                    description: 'Higher priority wins when two entries own the same bone.',
                    type: 'number', value: 0, min: -1000, max: 1000, step: 1,
                },
                behavior: {
                    label: 'Behavior',
                    description: 'What happens when this animation competes with an active entry.',
                    type: 'select',
                    options: { replace: 'Replace', queue: 'Queue', reject_lower_priority: 'Reject lower priority', finish_then_queue: 'Finish then queue', hold_final_pose: 'Hold final pose' },
                    value: 'replace',
                },
                mask: {
                    label: 'Bone Mask',
                    description: 'Optional comma-separated Minecraft bones. Empty means all bones.',
                    type: 'text', value: '',
                },
                ws_strafe: {
                    label: 'W/S strafe scale',
                    description: 'Scales procedural forward/backward body pitch. 0 disables it; 1 is default.',
                    type: 'number', value: 0, min: 0, max: 1, step: 1,
                },
                ad_strafe: {
                    label: 'A/D strafe scale',
                    description: 'Scales procedural lateral bank and limb push. 0 disables it; 1 is default.',
                    type: 'number', value: 0, min: 0, max: 1, step: 1,
                },
                section_mode: {
                    label: 'Export sections',
                    description:
                        '"TP only" — no section header (backward-compatible, same values for TP and FP).\n' +
                        '"FP only" — prefix with  section: fp  (paste into combined file).\n' +
                        '"Both TP + FP" — one file with section: tp then section: fp (same keyframes; tune the fp block in the file or re-import it into Blockbench).',
                    type: 'select',
                    options: {
                        tp_only:  'TP only (no section header)',
                        fp_only:  'FP only  (section: fp)',
                        both:     'Both TP + FP  (section: tp  /  section: fp)',
                    },
                    value: 'tp_only',
                },
                include_comments: {
                    label: 'Include bone-name comments',
                    type: 'checkbox', value: true,
                },
            },
            onConfirm(form) {
                const blockVanilla = form.block_vanilla;
                const loopAnim     = form.loop;
                const parsedReturnTicks = Number(form.return_ticks);
                const returnTicks  = Number.isFinite(parsedReturnTicks)
                    ? Math.max(0, Math.round(parsedReturnTicks)) : 5;
                const firstPerson  = form.first_person;
                const layer         = String(form.layer || 'full_body');
                const priority      = Number.isFinite(Number(form.priority)) ? Math.round(Number(form.priority)) : 0;
                const behavior      = String(form.behavior || 'replace');
                const mask          = String(form.mask || '').trim();
                const wsStrafe      = Number.isFinite(Number(form.ws_strafe)) ? Number(form.ws_strafe) : 1;
                const adStrafe      = Number.isFinite(Number(form.ad_strafe)) ? Number(form.ad_strafe) : 1;
                const sectionMode  = form.section_mode;
                const comments     = form.include_comments;
                const duration     = round4(anim.length || 1);
                const times        = collectKeyframeTimes(anim);
                const bodyLines    = buildKeyframeLines(anim, times, comments);

                const out = [];
                out.push('# Smooth Animations .smanim runtime modifiers');
                out.push('# layer controls bone ownership; priority breaks same-layer ties; behavior controls interruption; mask limits ownership.');
                out.push('');
                out.push(`name: ${anim.name}`);
                out.push(`blockVanilla: ${blockVanilla}`);
                if (firstPerson || sectionMode !== 'tp_only') out.push(`firstPerson: true`);
                out.push(`loop: ${loopAnim}`);
                out.push(`returnTicks: ${returnTicks}`);
                out.push(`duration: ${duration}`);
                out.push(`layer: ${layer}`);
                out.push(`priority: ${priority}`);
                out.push(`behavior: ${behavior}`);
                if (mask) out.push(`mask: ${mask}`);
                out.push(`wsStrafe: ${round4(wsStrafe)}`);
                out.push(`adStrafe: ${round4(adStrafe)}`);
                out.push('');

                if (sectionMode === 'tp_only') {
                    out.push(...bodyLines);

                } else if (sectionMode === 'fp_only') {
                    out.push('section: fp');
                    out.push('');
                    out.push(...bodyLines);

                } else {
                    out.push('section: tp');
                    out.push('');
                    out.push(...bodyLines);
                    out.push('');
                    out.push('# ─────────────────────────────────────────────────────────────────────');
                    out.push('# section: fp — tune these values for first-person camera-space view.');
                    out.push('# Tips:');
                    out.push('#   • rotX tilts the hand toward/away from the centre of the screen.');
                    out.push('#   • rotY swings the arm left/right relative to the camera.');
                    out.push('#   • rotZ rolls the arm around its length axis.');
                    out.push('#   • Start by cutting all values to ~60-70% of the TP values.');
                    out.push('#   • Press F3+T in-game after saving the file to reload without restarting.');
                    out.push('# ─────────────────────────────────────────────────────────────────────');
                    out.push('section: fp');
                    out.push('');
                    out.push(...bodyLines);
                }

                Blockbench.export({
                    type:       'SmoothAnimations Script',
                    extensions: ['smanim'],
                    name:       anim.name,
                    content:    out.join('\n').trimEnd() + '\n',
                    startpath:  anim.name,
                });
            },
        }).show();
    }

    function importSmanim() {
        Blockbench.import({
            extensions: ['smanim'],
            type:       'SmoothAnimations Script',
            readtype:   'text',
            title:      'Import .smanim',
        }, (files) => {
            for (const file of files)
                parseSmanim(file.content, file.name.replace(/\.smanim$/i, ''));
        });
    }

    function parseSmanim(source, defaultName) {
        let animName     = defaultName || 'imported';
        let loopMode     = 'once';
        let duration     = null;

        const tpBlocks = {};
        const fpBlocks = {};

        let currentSection = null;
        let currentTime    = null;
        let isTimeBased    = false;
        let hasMotionVars  = false;
        let hasSections    = false;

        for (const raw of source.split(/\r?\n/)) {
            const line = raw.trim();
            if (!line || line.startsWith('#')) continue;

            const colonIdx = line.indexOf(':');

            if (colonIdx > 0 && !line.includes('.')) {
                const key = line.substring(0, colonIdx).trim().toLowerCase();
                const val = line.substring(colonIdx + 1).trim();

                if      (key === 'name')         { animName = val; }
                else if (key === 'loop')         { loopMode = val === 'true' ? 'loop' : 'once'; }
                else if (key === 'duration')     { duration = parseFloat(val); }
                else if (key === 'blockvanilla') { /* mod-side, skip */ }
                else if (key === 'layer' || key === 'priority' || key === 'behavior' || key === 'mask' || key === 'bones' || key === 'wsstrafe' || key === 'adstrafe' || key === 'forwardstrafe' || key === 'sidestrafe') { /* runtime metadata, skip */ }
                else if (key === 'firstperson')  { /* mod-side, skip */ }
                else if (key === 'fpcompanion')  { /* legacy field, skip */ }
                else if (key === 'section') {
                    const sv = val.trim().toLowerCase();
                    currentSection = (sv === 'fp') ? 'fp' : 'tp';
                    hasSections = true;
                    currentTime = null;
                }
                else if (key === 'time') {
                    isTimeBased = true;
                    currentTime = parseFloat(val);
                    const target = (currentSection === 'fp') ? fpBlocks : tpBlocks;
                    if (!target[currentTime]) target[currentTime] = {};
                }
                continue;
            }

            const dotIdx = line.indexOf('.');
            if (dotIdx <= 0 || currentTime === null) continue;

            const bone = line.substring(0, dotIdx).trim();
            const rest = line.substring(dotIdx + 1);

            let opSign, channel, exprStr;
            const plusEq  = rest.indexOf('+=');
            const minusEq = rest.indexOf('-=');

            if (plusEq >= 0 && (minusEq < 0 || plusEq < minusEq)) {
                opSign = +1; channel = rest.substring(0, plusEq).trim(); exprStr = rest.substring(plusEq + 2).trim();
            } else if (minusEq >= 0) {
                opSign = -1; channel = rest.substring(0, minusEq).trim(); exprStr = rest.substring(minusEq + 2).trim();
            } else {
                const eq = rest.indexOf('=');
                if (eq < 0) continue;
                opSign = +1; channel = rest.substring(0, eq).trim(); exprStr = rest.substring(eq + 1).trim();
            }

            if (!channel || !exprStr) continue;
            if (/\bd[1-4]\b/.test(exprStr)) hasMotionVars = true;

            const value = opSign * evalExpr(exprStr);
            const target = (currentSection === 'fp') ? fpBlocks : tpBlocks;
            if (!target[currentTime]) target[currentTime] = {};
            if (!target[currentTime][bone]) target[currentTime][bone] = {};
            target[currentTime][bone][channel] = (target[currentTime][bone][channel] || 0) + value;
        }

        if (hasMotionVars) {
            Blockbench.showMessageBox({
                title: 'Import .smanim — Note',
                message: `"${animName}" uses motion-state variables (d1–d4).\n\nThese are evaluated at 0 in Blockbench. Full behaviour runs in-game.`,
            });
        }

        Undo.initEdit({ animations: [] });

        const hasFP = Object.keys(fpBlocks).length > 0;
        const hasTP = Object.keys(tpBlocks).length > 0;

        if (hasTP || !hasFP) {
            buildAnimation(animName, loopMode, duration, tpBlocks, isTimeBased);
            if (hasSections && hasFP)
                Blockbench.showStatusMessage(`Imported TP: ${animName} — importing FP as ${animName}_fp`);
            else
                Blockbench.showStatusMessage('Imported: ' + animName);
        }

        if (hasFP) {
            buildAnimation(animName + '_fp', loopMode, duration, fpBlocks, isTimeBased);
            if (!hasTP) Blockbench.showStatusMessage('Imported FP companion: ' + animName + '_fp');
        }

        Undo.finishEdit('Import .smanim');
    }

    function buildAnimation(name, loopMode, duration, blocks, isTimeBased) {
        const sortedTimes = Object.keys(blocks).map(Number).filter(n => !isNaN(n)).sort((a, b) => a - b);

        let animLength;
        if (duration !== null) {
            animLength = duration;
        } else if (sortedTimes.length > 0) {
            animLength = Math.max(...sortedTimes) + PEAK_TIME;
        } else {
            animLength = PEAK_TIME * 2;
        }

        const anim = new Animation({ name, loop: loopMode, length: animLength });
        anim.add(true);

        if (!isTimeBased || sortedTimes.length === 0) return;

        const allBones = new Set();
        for (const bd of Object.values(blocks)) for (const b of Object.keys(bd)) allBones.add(b);
        if (!blocks[0]) {
            const rest = {};
            for (const b of allBones) rest[b] = { rotX: 0, rotY: 0, rotZ: 0, posX: 0, posY: 0, posZ: 0 };
            applyBoneData(anim, rest, 0);
        }

        for (const t of sortedTimes) applyBoneData(anim, blocks[t], t);
    }

    function applyBoneData(anim, boneData, time) {
        for (const [mcBone, channels] of Object.entries(boneData)) {
            const bbBone = mcToBB(mcBone);
            if (!anim.animators[bbBone])
                anim.animators[bbBone] = new BoneAnimator(bbBone, anim, bbBone);
            const animator = anim.animators[bbBone];
            const rx = -(channels['rotX'] || 0), ry = -(channels['rotY'] || 0), rz = channels['rotZ'] || 0;
            const px = -(channels['posX'] || 0), py = -(channels['posY'] || 0), pz = channels['posZ'] || 0;

            if (rx || ry || rz) animator.addKeyframe({ channel: 'rotation', time, data_points: [{ x: String(round4(rx)), y: String(round4(ry)), z: String(round4(rz)) }] });
            if (px || py || pz) animator.addKeyframe({ channel: 'position', time, data_points: [{ x: String(round4(px)), y: String(round4(py)), z: String(round4(pz)) }] });
        }
    }

    let exportAction, importAction, referenceAction;

    function showModifierReference() {
        Blockbench.showMessageBox({
            title: 'SmoothAnimations .smanim modifiers',
            message:
                'Header modifiers:\n\n' +
                'blockVanilla: true|false — clear vanilla pose before applying the script.\n' +
                'loop: true|false — loop the timeline/phase.\n' +
                'duration: seconds — total timeline length; phase duration overrides it.\n' +
                'returnTicks: ticks — blend back to the default pose after a keyframed clip.\n' +
                'firstPerson: true|false — enable the first-person arm track.\n' +
                'layer: locomotion|full_body|upper_body|head|item|first_person|equipment — ownership group.\n' +
                'priority: integer — higher priority wins when entries compete for a bone.\n' +
                'behavior: replace|queue|reject_lower_priority|finish_then_queue|hold_final_pose — interruption policy.\n' +
                'mask: bone_a,bone_b — optional comma-separated ownership mask; empty means all bones.\n\n' +
                'wsStrafe: number — scales W/S whole-body pitch; 0 disables it, 1 is default.\n' +
                'adStrafe: number — scales A/D bank and lateral limb push; 0 disables it, 1 is default.\n\n' +
                'Timeline modifiers:\n' +
                'phase: name — starts a multi-phase state. Each phase may have its own duration and loop value.\n' +
                'section: tp|fp — separates third-person and first-person keyframes.\n\n' +
                'Runtime variables:\n' +
                'd0/d1/d2/d3 are the original runtime slots; d5-d8 expose velocity/inertia values in the current mod runtime.\n\n' +
                'Example:\n' +
                'layer: upper_body\npriority: 30\nbehavior: finish_then_queue\nmask: right_arm,right_sleeve\n',
        });
    }

    Plugin.register('smooth_animations_exporter', {
        title:       'SmoothAnimations (.smanim) Plugin',
        author:      'galad',
        description: 'Export/import .smanim scripts for the SmoothAnimations mod',
        version:     '1.0.0',
        min_version: '4.8.0',
        variant:     'both',
        tags:        ['Animation', 'Minecraft: Java Edition'],

        onload() {
            exportAction = new Action('smanim_export', {
                name:        'Export as .smanim…',
                description: 'Export the selected animation as a SmoothAnimations script',
                icon:        'file_upload',
                category:    'animation',
                click:       exportSmanim,
            });
            importAction = new Action('smanim_import', {
                name:        'Import .smanim…',
                description: 'Import a SmoothAnimations script as a Blockbench animation',
                icon:        'file_download',
                category:    'animation',
                click:       importSmanim,
            });
            referenceAction = new Action('smanim_reference', {
                name:        '.smanim modifiers reference',
                description: 'Show supported SmoothAnimations runtime modifiers',
                icon:        'help_outline',
                category:    'animation',
                click:       showModifierReference,
            });
            MenuBar.addAction(exportAction, 'animation');
            MenuBar.addAction(importAction, 'animation');
            MenuBar.addAction(referenceAction, 'animation');
        },

        onunload() {
            exportAction && exportAction.delete();
            importAction && importAction.delete();
            referenceAction && referenceAction.delete();
        },
    });
})();
