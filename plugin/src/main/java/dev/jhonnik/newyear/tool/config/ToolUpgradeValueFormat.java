package dev.jhonnik.newyear.tool.config;

import dev.matswuuu.simulator.util.NumberUtils;

public enum ToolUpgradeValueFormat {

    NUMBER {
        @Override
        public String format(double value) {
            return NumberUtils.prettyFormat(value);
        }
    },

    MULTIPLIER {
        @Override
        public String format(double value) {
            return "x" + NumberUtils.prettyFormat(value);
        }
    },

    PERCENT {
        @Override
        public String format(double value) {
            return NumberUtils.prettyFormat(value * 100) + "%";
        }
    };

    public abstract String format(double value);
}
