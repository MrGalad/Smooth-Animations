package com.galad.smoothanimations.smanim;

import com.galad.smoothanimations.SmoothAnimations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import com.galad.smoothanimations.anim.AnimationBehavior;
import com.galad.smoothanimations.anim.AnimationLayer;

public final class SmanimParser {

    private SmanimParser() {}

    private static final class PhaseAccum {
        final String name;
        boolean loop     = false;
        float   duration = -1f;
        final List<float[]>                         timeList  = new ArrayList<>();
        final List<Map<String, Map<String, Float>>> blockList = new ArrayList<>();
        int currentBlock = -1;

        PhaseAccum(String name) { this.name = name; }
    }

    public static SmanimScript parse(String source, String debugName) {
        String  name         = null;
        boolean blockVanilla = false;
        boolean loop         = false;
        float   duration     = -1f;
        boolean firstPersonCamera = false;
        boolean showLeftArm = true;
        int returnTicks = 5;
        AnimationLayer runtimeLayer = AnimationLayer.FULL_BODY;
        int runtimePriority = 0;
        AnimationBehavior runtimeBehavior = AnimationBehavior.REPLACE;
        Set<String> runtimeMask = new LinkedHashSet<>();
        float wsStrafe = 1f;
        float adStrafe = 1f;

        List<SmanimBoneOp> ops = new ArrayList<>();

        List<float[]>                         timeList  = new ArrayList<>();
        List<Map<String, Map<String, Float>>> blockList = new ArrayList<>();

        List<float[]>                         firstPersonTimeList  = new ArrayList<>();
        List<Map<String, Map<String, Float>>> firstPersonBlockList = new ArrayList<>();
        boolean firstPersonView = false;

        boolean isKeyframed  = false;
        int     currentBlock = -1;
        List<PhaseAccum> phaseAccums = new ArrayList<>();
        PhaseAccum       currentPhase = null; // null until first `phase:` header

        int lineNum = 0;
        for (String raw : source.split("\r?\n")) {
            lineNum++;
            String line = raw.trim();

            if (line.isEmpty() || line.startsWith("#")) continue;

            int colonIdx = line.indexOf(':');
            if (colonIdx > 0 && !line.substring(0, colonIdx).contains(".")) {
                String key   = line.substring(0, colonIdx).trim().toLowerCase();
                String value = line.substring(colonIdx + 1).trim();

                switch (key) {
                    case "name"         -> name = value;
                    case "blockvanilla" -> blockVanilla = value.equalsIgnoreCase("true");
                    case "layer" -> {
                        try { runtimeLayer = AnimationLayer.valueOf(value.toUpperCase().replace('-', '_')); }
                        catch (IllegalArgumentException ignored) { SmoothAnimations.LOGGER.warn("[SmoothAnimations] {} line {}: unknown layer '{}'", debugName, lineNum, value); }
                    }
                    case "priority" -> {
                        try { runtimePriority = Integer.parseInt(value); }
                        catch (NumberFormatException ignored) { SmoothAnimations.LOGGER.warn("[SmoothAnimations] {} line {}: invalid priority '{}'", debugName, lineNum, value); }
                    }
                    case "behavior" -> {
                        try { runtimeBehavior = AnimationBehavior.valueOf(value.toUpperCase().replace('-', '_')); }
                        catch (IllegalArgumentException ignored) { SmoothAnimations.LOGGER.warn("[SmoothAnimations] {} line {}: unknown behavior '{}'", debugName, lineNum, value); }
                    }
                    case "mask", "bones" -> {
                        for (String bone : value.split(",")) if (!bone.isBlank()) runtimeMask.add(bone.trim().toLowerCase());
                    }
                    case "wsstrafe", "forwardstrafe" -> {
                        try { wsStrafe = Float.parseFloat(value); }
                        catch (NumberFormatException ignored) { SmoothAnimations.LOGGER.warn("[SmoothAnimations] {} line {}: invalid wsStrafe '{}'", debugName, lineNum, value); }
                    }
                    case "adstrafe", "sidestrafe" -> {
                        try { adStrafe = Float.parseFloat(value); }
                        catch (NumberFormatException ignored) { SmoothAnimations.LOGGER.warn("[SmoothAnimations] {} line {}: invalid adStrafe '{}'", debugName, lineNum, value); }
                    }


                    case "view", "section" -> firstPersonView =
                            value.equalsIgnoreCase("first_person")
                            || value.equalsIgnoreCase("firstperson")
                            || value.equalsIgnoreCase("fp");

                    case "firstperson" -> firstPersonCamera = value.equalsIgnoreCase("true");
                    case "showleftarm" -> showLeftArm = value.equalsIgnoreCase("true");
                    case "returnticks" -> {
                        try {
                            returnTicks = Math.max(0, Integer.parseInt(value));
                        } catch (NumberFormatException ex) {
                            SmoothAnimations.LOGGER.warn(
                                    "[SmoothAnimations] {} line {}: invalid returnTicks '{}'; using default 5",
                                    debugName, lineNum, value);
                            returnTicks = 5;
                        }
                    }
                    case "lefthand", "fpcompanion" -> { }

                    case "loop" -> {
                        if (currentPhase != null) currentPhase.loop = value.equalsIgnoreCase("true");
                        else                      loop              = value.equalsIgnoreCase("true");
                    }

                    case "duration" -> {
                        try {
                            float v = Float.parseFloat(value);
                            if (currentPhase != null) currentPhase.duration = v;
                            else                      duration              = v;
                        } catch (NumberFormatException e) {
                            SmoothAnimations.LOGGER.warn(
                                "[SmoothAnimations] {} line {}: bad duration '{}', using auto",
                                debugName, lineNum, value);
                        }
                    }

                    case "phase" -> {
                        currentPhase = new PhaseAccum(value);
                        phaseAccums.add(currentPhase);
                    }

                    case "time" -> {
                        isKeyframed = true;
                        try {
                            float t = Float.parseFloat(value);
                            if (currentPhase != null) {
                                currentPhase.timeList.add(new float[]{t});
                                currentPhase.blockList.add(new LinkedHashMap<>());
                                currentPhase.currentBlock = currentPhase.timeList.size() - 1;
                            } else if (firstPersonView) {
                                firstPersonTimeList.add(new float[]{t});
                                firstPersonBlockList.add(new LinkedHashMap<>());
                                currentBlock = firstPersonTimeList.size() - 1;
                            } else {
                                timeList.add(new float[]{t});
                                blockList.add(new LinkedHashMap<>());
                                currentBlock = timeList.size() - 1;
                            }
                        } catch (NumberFormatException e) {
                            SmoothAnimations.LOGGER.warn(
                                "[SmoothAnimations] {} line {}: bad time value '{}', block skipped",
                                debugName, lineNum, value);
                            if (currentPhase != null) currentPhase.currentBlock = -1;
                            else                      currentBlock              = -1;
                        }
                    }

                    default -> SmoothAnimations.LOGGER.warn(
                            "[SmoothAnimations] {} line {}: unknown header '{}'",
                            debugName, lineNum, key);
                }
                continue;
            }
            if (currentPhase != null) {
                if (currentPhase.currentBlock < 0) continue;
                parseKeyframedOp(line, debugName, lineNum,
                        currentPhase.blockList.get(currentPhase.currentBlock));
            } else if (isKeyframed) {
                if (currentBlock < 0) continue;
                parseKeyframedOp(line, debugName, lineNum, blockList.get(currentBlock));
            } else {
                SmanimBoneOp op = parseBoneOp(line, debugName, lineNum);
                if (op != null) ops.add(op);
            }
        }
        if (name == null || name.isBlank()) {
            name = fallbackName(debugName);
            if (name == null || name.isBlank()) {
                SmoothAnimations.LOGGER.error(
                        "[SmoothAnimations] {} has no usable animation name — script ignored.", debugName);
                return null;
            }
            SmoothAnimations.LOGGER.warn(
                    "[SmoothAnimations] {} has no 'name:' field; using filename '{}'.",
                    debugName, name);
        }

        SmanimRuntimeMetadataRegistry.put(name, new SmanimRuntimeMetadata(
                runtimeLayer, runtimePriority, runtimeBehavior, Set.copyOf(runtimeMask), wsStrafe, adStrafe));

        if (!phaseAccums.isEmpty()) {
            List<SmanimPhase> phases = new ArrayList<>();
            for (PhaseAccum acc : phaseAccums) {
                List<SmanimKeyframeBlock> kfs = buildKeyframes(acc.timeList, acc.blockList);
                float phaseDur = (acc.duration >= 0f)
                        ? acc.duration
                        : (kfs.isEmpty() ? 0f : kfs.get(kfs.size() - 1).time());
                phases.add(new SmanimPhase(acc.name, phaseDur, acc.loop,
                        Collections.unmodifiableList(kfs)));
            }
            return SmanimScript.phased(name, blockVanilla,
                    Collections.unmodifiableList(phases),
                    firstPersonCamera, returnTicks, showLeftArm);

        } else if (isKeyframed) {
            List<SmanimKeyframeBlock> kfs = buildKeyframes(timeList, blockList);
            List<SmanimKeyframeBlock> firstPersonKfs =
                    buildKeyframes(firstPersonTimeList, firstPersonBlockList);
            float dur = (duration >= 0f) ? duration
                    : (kfs.isEmpty()
                        ? (firstPersonKfs.isEmpty() ? 1f : firstPersonKfs.get(firstPersonKfs.size() - 1).time())
                        : kfs.get(kfs.size() - 1).time());
            return SmanimScript.keyframed(name, blockVanilla, loop, dur,
                    Collections.unmodifiableList(kfs),
                    Collections.unmodifiableList(firstPersonKfs),
                    firstPersonCamera, returnTicks, showLeftArm);

        } else {
            return SmanimScript.legacy(name, blockVanilla,
                    Collections.unmodifiableList(ops),
                    firstPersonCamera, returnTicks, showLeftArm);
        }
    }

    private static String fallbackName(String debugName) {
        if (debugName == null || debugName.isBlank()) return null;
        String path = debugName.replace('\\', '/');
        int slash = path.lastIndexOf('/');
        String file = slash >= 0 ? path.substring(slash + 1) : path;
        if (file.endsWith(".smanim")) file = file.substring(0, file.length() - ".smanim".length());
        return file.isBlank() ? null : file;
    }

    private static List<SmanimKeyframeBlock> buildKeyframes(
            List<float[]> timeList,
            List<Map<String, Map<String, Float>>> blockList) {

        int n = timeList.size();
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        java.util.Arrays.sort(order, (a, b) -> Float.compare(timeList.get(a)[0], timeList.get(b)[0]));

        List<SmanimKeyframeBlock> out = new ArrayList<>(n);
        for (int idx : order) {
            float t = timeList.get(idx)[0];
            Map<String, Map<String, Float>> raw    = blockList.get(idx);
            Map<String, Map<String, Float>> frozen = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Float>> e : raw.entrySet()) {
                frozen.put(e.getKey(), Collections.unmodifiableMap(e.getValue()));
            }
            out.add(new SmanimKeyframeBlock(t, Collections.unmodifiableMap(frozen)));
        }
        return out;
    }

    private static void parseKeyframedOp(String line, String src, int lineNum,
                                          Map<String, Map<String, Float>> block) {
        int dotIdx = line.indexOf('.');
        if (dotIdx <= 0) return;

        String bone = line.substring(0, dotIdx).trim();
        String rest = line.substring(dotIdx + 1);

        char   opSign;
        String channel, exprStr;

        int plusEq  = rest.indexOf("+=");
        int minusEq = rest.indexOf("-=");

        if (plusEq >= 0 && (minusEq < 0 || plusEq < minusEq)) {
            opSign  = '+';
            channel = rest.substring(0, plusEq).trim();
            exprStr = rest.substring(plusEq + 2).trim();
        } else if (minusEq >= 0) {
            opSign  = '-';
            channel = rest.substring(0, minusEq).trim();
            exprStr = rest.substring(minusEq + 2).trim();
        } else {
            int eq = rest.indexOf('=');
            if (eq < 0) {
                SmoothAnimations.LOGGER.warn(
                    "[SmoothAnimations] {} line {}: no operator in bone-op: '{}'", src, lineNum, line);
                return;
            }
            opSign  = '=';
            channel = rest.substring(0, eq).trim();
            exprStr = rest.substring(eq + 1).trim();
        }

        if (channel.isEmpty() || exprStr.isEmpty()) return;

        float value;
        try {
            SmanimExpr expr = SmanimParser.parseExpression(exprStr);
            value = expr.eval(new SmanimContext(1f, 0f, 0f, 0f, 0f));
        } catch (Exception ex) {
            SmoothAnimations.LOGGER.warn(
                "[SmoothAnimations] {} line {}: expression error '{}': {}",
                src, lineNum, exprStr, ex.getMessage());
            return;
        }

        if (opSign == '-') value = -value;

        block.computeIfAbsent(bone, k -> new LinkedHashMap<>())
             .merge(channel, value, opSign == '=' ? (a, b) -> b : Float::sum);
    }

    private static SmanimBoneOp parseBoneOp(String line, String src, int lineNum) {
        int dotIdx = line.indexOf('.');
        if (dotIdx <= 0) {
            SmoothAnimations.LOGGER.warn(
                    "[SmoothAnimations] {} line {}: skipping unrecognised line: '{}'", src, lineNum, line);
            return null;
        }

        String bone = line.substring(0, dotIdx).trim();
        String rest = line.substring(dotIdx + 1);

        char   op;
        String channel, exprStr;

        int plusEq  = rest.indexOf("+=");
        int minusEq = rest.indexOf("-=");

        if (plusEq >= 0 && (minusEq < 0 || plusEq < minusEq)) {
            op      = '+';
            channel = rest.substring(0, plusEq).trim();
            exprStr = rest.substring(plusEq + 2).trim();
        } else if (minusEq >= 0) {
            op      = '-';
            channel = rest.substring(0, minusEq).trim();
            exprStr = rest.substring(minusEq + 2).trim();
        } else {
            int eq = rest.indexOf('=');
            if (eq < 0) {
                SmoothAnimations.LOGGER.warn(
                        "[SmoothAnimations] {} line {}: no operator in bone-op: '{}'", src, lineNum, line);
                return null;
            }
            op      = '=';
            channel = rest.substring(0, eq).trim();
            exprStr = rest.substring(eq + 1).trim();
        }

        if (channel.isEmpty() || exprStr.isEmpty()) {
            SmoothAnimations.LOGGER.warn(
                    "[SmoothAnimations] {} line {}: malformed bone-op: '{}'", src, lineNum, line);
            return null;
        }

        try {
            SmanimExpr expr = parseExpression(exprStr);
            return new SmanimBoneOp(bone, channel, op, expr);
        } catch (Exception ex) {
            SmoothAnimations.LOGGER.warn(
                    "[SmoothAnimations] {} line {}: expression parse error '{}': {}",
                    src, lineNum, exprStr, ex.getMessage());
            return null;
        }
    }

    static SmanimExpr parseExpression(String src) {
        List<Token> tokens = tokenize(src);
        Parser parser = new Parser(tokens);
        return parser.parseAdditive();
    }

    private enum TT { NUM, IDENT, PLUS, MINUS, STAR, SLASH, LPAREN, RPAREN, COMMA, EOF }

    private record Token(TT type, float num, String text) {
        static Token of(TT t)        { return new Token(t, 0f, null); }
        static Token number(float v)    { return new Token(TT.NUM,   v,  null); }
        static Token identifier(String s) { return new Token(TT.IDENT, 0f, s); }
    }

    private static List<Token> tokenize(String src) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < src.length()) {
            char c = src.charAt(i);
            if (Character.isWhitespace(c)) { i++; continue; }

            if (Character.isDigit(c) || (c == '.' && i + 1 < src.length() && Character.isDigit(src.charAt(i + 1)))) {
                int start = i;
                while (i < src.length() && (Character.isDigit(src.charAt(i)) || src.charAt(i) == '.')) i++;
                out.add(Token.number(Float.parseFloat(src.substring(start, i))));
                continue;
            }

            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < src.length() && (Character.isLetterOrDigit(src.charAt(i)) || src.charAt(i) == '_')) i++;
                out.add(Token.identifier(src.substring(start, i)));
                continue;
            }

            switch (c) {
                case '+' -> out.add(Token.of(TT.PLUS));
                case '-' -> out.add(Token.of(TT.MINUS));
                case '*' -> out.add(Token.of(TT.STAR));
                case '/' -> out.add(Token.of(TT.SLASH));
                case '(' -> out.add(Token.of(TT.LPAREN));
                case ')' -> out.add(Token.of(TT.RPAREN));
                case ',' -> out.add(Token.of(TT.COMMA));
            }
            i++;
        }
        out.add(Token.of(TT.EOF));
        return out;
    }

    private static final class Parser {
        private final List<Token> tokens;
        private int pos;

        Parser(List<Token> tokens) { this.tokens = tokens; }

        SmanimExpr parseAdditive() {
            SmanimExpr left = parseMultiplicative();
            while (peekToken().type == TT.PLUS || peekToken().type == TT.MINUS) {
                char op = consumeToken().type == TT.PLUS ? '+' : '-';
                left = new SmanimExpr.BinOp(left, op, parseMultiplicative());
            }
            return left;
        }

        SmanimExpr parseMultiplicative() {
            SmanimExpr left = parseUnary();
            while (peekToken().type == TT.STAR || peekToken().type == TT.SLASH) {
                char op = consumeToken().type == TT.STAR ? '*' : '/';
                left = new SmanimExpr.BinOp(left, op, parseUnary());
            }
            return left;
        }

        SmanimExpr parseUnary() {
            if (peekToken().type == TT.MINUS) { consumeToken(); return new SmanimExpr.Neg(parseUnary()); }
            return parsePrimary();
        }

        SmanimExpr parsePrimary() {
            Token t = peekToken();

            if (t.type == TT.NUM) { consumeToken(); return new SmanimExpr.Num(t.num); }

            if (t.type == TT.IDENT) {
                String name = t.text;
                consumeToken();
                if (peekToken().type == TT.LPAREN) {
                    consumeToken();
                    List<SmanimExpr> args = new ArrayList<>();
                    if (peekToken().type != TT.RPAREN) {
                        args.add(parseAdditive());
                        while (peekToken().type == TT.COMMA) { consumeToken(); args.add(parseAdditive()); }
                    }
                    if (peekToken().type == TT.RPAREN) consumeToken();
                    return new SmanimExpr.Func(name, args.toArray(SmanimExpr[]::new));
                }
                if (name.length() == 2 && name.charAt(0) == 'd' && Character.isDigit(name.charAt(1))) {
                    int slot = name.charAt(1) - '0';
                    if (slot <= 8) return new SmanimExpr.Var(slot);
                }
                SmoothAnimations.LOGGER.warn("[SmoothAnimations] Unknown variable '{}' in expression — using 0", name);
                return new SmanimExpr.Num(0f);
            }

            if (t.type == TT.LPAREN) {
                consumeToken();
                SmanimExpr inner = parseAdditive();
                if (peekToken().type == TT.RPAREN) consumeToken();
                return inner;
            }

            return new SmanimExpr.Num(0f);
        }

        private Token peekToken()    { return tokens.get(Math.min(pos, tokens.size() - 1)); }
        private Token consumeToken() { Token t = peekToken(); pos++; return t; }
    }
}
