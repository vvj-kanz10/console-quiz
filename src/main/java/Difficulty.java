public enum Difficulty {
    EASY, MEDIUM, HARD;

    // Turns text like "easy" or "HARD" into a Difficulty. Returns null if it isn't one.
    public static Difficulty parse(String text) {
        try {
            return Difficulty.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}