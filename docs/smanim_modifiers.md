# Smooth Animations `.smanim` modifiers

The `.smanim` format is a plain-text animation format. It supports legacy expression scripts, keyframed timelines, multi-phase animations, third-person and first-person sections, and optional FSK-style runtime metadata. The Blockbench exporter writes these fields into the existing `.smanim` format; it does not create `.fsk` files.

## Header modifiers

| Modifier | Values | Purpose |
|---|---|---|
| `name` | Text | Runtime animation identifier. If omitted, the resource filename is used. |
| `blockVanilla` | `true` or `false` | Clears the vanilla pose before applying the animation. Use `true` when the script fully owns its bones; use `false` for additive overlays. |
| `loop` | `true` or `false` | Loops the keyframed animation or the current phase. A looping phase remains active until the controller advances or stops it. |
| `duration` | Seconds | Timeline length. In a phase, the phase duration overrides the top-level duration. If omitted, duration is inferred from the last keyframe. |
| `returnTicks` | Non-negative integer | Number of ticks used by keyframed playback to blend back toward the default pose after completion. |
| `firstPerson` | `true` or `false` | Enables first-person arm handling for the script. It does not replace the `section: fp` track. |
| `layer` | `locomotion`, `full_body`, `upper_body`, `head`, `item`, `first_person`, `equipment` | Declares which animation ownership layer the entry belongs to. Layers describe intent and ownership; they are not a visual blend amount. |
| `priority` | Integer | Resolves conflicts between entries competing for the same bone. A higher priority wins within the runtime’s ownership rules. |
| `behavior` | `replace`, `queue`, `reject_lower_priority`, `finish_then_queue`, `hold_final_pose` | Controls what happens when a new entry competes with an active entry. |
| `mask` or `bones` | Comma-separated bone names | Restricts the entry’s ownership to specific bones. An empty mask means all bones. Example: `mask: right_arm,right_sleeve`. |
| `wsStrafe` | Number, normally `0`–`1` | Scales the procedural W/S forward/backward whole-body pitch. `0` disables W/S pitch, `1` is the default, and values above `1` exaggerate it. Negative values mirror the direction. |
| `adStrafe` | Number, normally `0`–`1` | Scales the procedural A/D bank and lateral limb push. `0` disables A/D response, `1` is the default, and values above `1` exaggerate it. Negative values mirror the direction. |

### Layer guidance

`locomotion` is appropriate for walking, flying, strafing, and movement follow-through. `full_body` owns the complete player pose. `upper_body` is useful for attacks and gestures that should leave the legs available to locomotion. `head` is intended for look or head-only effects. `item` is for held-item poses, `first_person` is for first-person arm presentation, and `equipment` is for suit or equipment overlays.

The current layer priority defaults are locomotion 10, full body 20, upper body 30, head 40, item 50, first person 60, and equipment 70. An explicit `priority` can refine conflicts within a layer or override the normal ordering when the runtime evaluates competing entries.

### Behavior guidance

`replace` immediately competes with the current entry. `queue` waits behind the active entry. `reject_lower_priority` prevents the new entry from replacing an active higher-priority entry. `finish_then_queue` lets the current entry finish, then starts the new one. `hold_final_pose` keeps the completed pose instead of returning immediately to the default pose.

## Timeline modifiers

A simple keyframed animation uses `time:` blocks:

```text
name: hover
blockVanilla: false
loop: true
duration: 3.0
layer: locomotion
priority: 10
behavior: replace
mask: body,head,left_arm,right_arm,left_leg,right_leg

time: 0.0
body.rotZ += 0

time: 1.5
body.rotZ += 4

time: 3.0
body.rotZ += 0
```

A multi-phase animation uses `phase:` blocks. Each phase can define its own `duration` and `loop` values:

```text
name: bow_attack
blockVanilla: true
layer: upper_body
mask: right_arm,right_sleeve
wsStrafe: 0.0
adStrafe: 0.75

phase: charge
duration: 0.25
loop: false

time: 0
right_arm.rotX += 0

time: 0.25
right_arm.rotX -= 70

phase: hold
duration: 0
loop: true

time: 0
right_arm.rotX -= 70
```

`section: tp` and `section: fp` split third-person and first-person tracks in one file. The Blockbench plugin can export a combined file or import the two sections as separate editable Blockbench animations.

## Bone operations

Each operation uses a bone, a channel, and an additive or subtractive value:

```text
right_arm.rotX -= 45
body.posY += 0.2
head.rotY += 8 * d0
```

Rotation channels are `rotX`, `rotY`, and `rotZ`. Position channels are `posX`, `posY`, and `posZ`. The exporter converts Blockbench axes to Minecraft axes automatically.

## Runtime variables

The legacy expression format exposes runtime slots through `d0` and later variables. The current runtime also passes movement and inertia values used by the procedural movement layer, including `d5` through `d8`. The Blockbench plugin evaluates runtime variables as zero while importing because their real values only exist in-game.

Use runtime variables for additive responses rather than baking movement into every animation. For example:

```text
body.rotZ += 5 * d5
right_arm.rotZ -= 8 * d5
```

Always test runtime-variable expressions in Minecraft because Blockbench cannot reproduce the player’s live velocity, look direction, or inertia state.

## Recommended modifier patterns

For a movement animation, use `layer: locomotion`, `behavior: replace`, a modest priority, and a mask covering only the bones that the movement clip owns. For a punch, use `layer: upper_body`, `behavior: finish_then_queue`, and a mask containing the attacking arm and sleeve. For a head-only look animation, use `layer: head` and a `head` mask. For first-person tuning, export `section: fp` and keep its arm values independent from the third-person track.

## Commands

Use `/smoothanimations reload` on the client to re-read all animation resources from the active resource packs without restarting the game. The `play` command now suggests all IDs currently present in the animation registry when you press Tab after `animation_id`; qualified IDs such as `smoothanimations:flighttest` are included when available.

```text
/smoothanimations reload
/smoothanimations play client <animation_id> <player> [block_vanilla] [blend_in_ms] [hold_at_tick]
```

## Commands

Use `/smoothanimations reload` on the client to re-read all animation resources from the active resource packs without restarting the game. The `play` command suggests all IDs currently present in the animation registry when you press Tab after `animation_id`; qualified IDs such as `smoothanimations:flighttest` are included when available.

```text
/smoothanimations reload
/smoothanimations play client <animation_id> <player> [block_vanilla] [blend_in_ms] [hold_at_tick]
```
