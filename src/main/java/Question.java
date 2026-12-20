public class Question {
    private final String text;
    private final String[] options;   // always 4
    private final int correctOption;  // 1-based, same as the user types
    private final Difficulty difficulty;

    public Question(String text, String[] options, int correctOption, Difficulty difficulty) {
        this.text = text;
        this.options = options;
        this.correctOption = correctOption;
        this.difficulty = difficulty;
    }

    public String getText() {
        return text;
    }

    public String[] getOptions() {
        return options;
    }

    public int getCorrectOption() {
        return correctOption;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public String getCorrectAnswerText() {
        return options[correctOption - 1];
    }

    public boolean isCorrect(int chosen) {
        return chosen == correctOption;
    }
}