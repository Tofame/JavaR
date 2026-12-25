package com.javar.appearance;

/**
 * Determines whether a paperdoll layer renders behind or in front of the base character body
 * for each facing {@link Direction}.
 */
public enum DirectionalDepth {
    ALWAYS_ABOVE {
        @Override
        public boolean isAboveBody(Direction direction) {
            return true;
        }
    },
    ALWAYS_BELOW {
        @Override
        public boolean isAboveBody(Direction direction) {
            return false;
        }
    },
    LEFT_HAND {
        @Override
        public boolean isAboveBody(Direction direction) {
            return direction == Direction.DOWN || direction == Direction.LEFT;
        }
    },
    RIGHT_HAND {
        @Override
        public boolean isAboveBody(Direction direction) {
            return direction == Direction.RIGHT || direction == Direction.DOWN;
        }
    },
    BACK_CAPE {
        @Override
        public boolean isAboveBody(Direction direction) {
            return direction == Direction.UP;
        }
    };

    public abstract boolean isAboveBody(Direction direction);
}
