package com.galad.smoothanimations.smanim;

public sealed interface SmanimExpr
        permits SmanimExpr.Num, SmanimExpr.Var, SmanimExpr.BinOp,
                SmanimExpr.Neg, SmanimExpr.Func {

    float eval(SmanimContext ctx);

    record Num(float value) implements SmanimExpr {
        @Override public float eval(SmanimContext ctx) { return value; }
    }

    record Var(int slot) implements SmanimExpr {
        @Override public float eval(SmanimContext ctx) { return ctx.get(slot); }
    }

    record BinOp(SmanimExpr left, char op, SmanimExpr right) implements SmanimExpr {
        @Override
        public float eval(SmanimContext ctx) {
            float l = left.eval(ctx);
            float r = right.eval(ctx);
            return switch (op) {
                case '+' -> l + r;
                case '-' -> l - r;
                case '*' -> l * r;
                case '/' -> r != 0f ? l / r : 0f;
                default  -> 0f;
            };
        }
    }

    record Neg(SmanimExpr inner) implements SmanimExpr {
        @Override public float eval(SmanimContext ctx) { return -inner.eval(ctx); }
    }

    record Func(String name, SmanimExpr[] args) implements SmanimExpr {
        @Override
        public float eval(SmanimContext ctx) {
            float a0 = args.length > 0 ? args[0].eval(ctx) : 0f;
            float a1 = args.length > 1 ? args[1].eval(ctx) : 0f;
            float a2 = args.length > 2 ? args[2].eval(ctx) : 0f;
            return switch (name) {
                case "min"   -> Math.min(a0, a1);
                case "max"   -> Math.max(a0, a1);
                case "abs"   -> Math.abs(a0);
                case "clamp" -> Math.clamp(a0, a1, a2);
                case "sin"   -> (float) Math.sin(Math.toRadians(a0));
                case "cos"   -> (float) Math.cos(Math.toRadians(a0));
                case "floor" -> (float) Math.floor(a0);
                case "ceil"  -> (float) Math.ceil(a0);
                case "sqrt"  -> (float) Math.sqrt(Math.max(0f, a0));
                case "pow"   -> (float) Math.pow(a0, a1);
                default      -> 0f;
            };
        }
    }
}
