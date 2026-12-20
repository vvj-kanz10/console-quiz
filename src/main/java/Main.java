import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {

    // Console colours (work in IntelliJ's Run window)
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";

    // Everything we need to remember about one player's attempt
    private static class PlayerResult {
        String name;
        Map<Question, Integer> answers; // question -> option the player chose (1-4)
        int score;

        PlayerResult(String name, Map<Question, Integer> answers, int score) {
            this.name = name;
            this.answers = answers;
            this.score = score;
        }
    }

    public static void main(String[] args) {
        List<Question> questions;
        try {
            questions = QuestionLoader.load("questions.txt");
        } catch (IOException e) {
            System.out.println("Could not read questions.txt: " + e.getMessage());
            return;
        }

        if (questions.isEmpty()) {
            System.out.println("No valid questions found in questions.txt");
            return;
        }

        Scanner sc = new Scanner(System.in);

        showWelcome();
        System.out.println("  1. START");
        System.out.println("  2. EXIT");
        int first = readNumber(sc, "Your choice (1-2): ", 1, 2);

        if (first == 1) {
            boolean again;
            do {
                playGame(sc, questions);

                System.out.println("\n  1. PLAY ANOTHER");
                System.out.println("  2. EXIT");
                again = readNumber(sc, "Your choice (1-2): ", 1, 2) == 1;
                if (again) {
                    System.out.println();
                }
            } while (again);
        }

        System.out.println("\nThanks for playing. Bye!");
        sc.close();
    }

    private static void showWelcome() {
        String line = "   WELCOME TO THE CONSOLE QUIZ   ";
        String border = "=".repeat(line.length());
        System.out.println(CYAN + BOLD + border);
        System.out.println(line);
        System.out.println(border + RESET);
        System.out.println("Answer MCQs solo or head-to-head with a friend.\n");
    }

    // One full game: setup, play, scores, review
    private static void playGame(Scanner sc, List<Question> allQuestions) {
        System.out.println("=== New Game ===");
        int players = readNumber(sc, "How many players? (1-2): ", 1, 2);

        String[] names = new String[players];
        List<Question> questions; // the bank this game draws from

        if (players == 2) {
            for (int i = 0; i < 2; i++) {
                names[i] = readName(sc, "Player " + (i + 1) + " name: ", "Player " + (i + 1));
            }
            questions = allQuestions; // 2-player mode uses every difficulty
            System.out.println("\nQuestions available: " + questions.size());
        } else {
            names[0] = "You";

            // Single player picks a difficulty
            System.out.println("\nChoose difficulty:");
            System.out.println("  1. EASY");
            System.out.println("  2. MEDIUM");
            System.out.println("  3. HARD");
            Difficulty level = Difficulty.values()[readNumber(sc, "Your choice (1-3): ", 1, 3) - 1];

            questions = new ArrayList<>();
            for (Question q : allQuestions) {
                if (q.getDifficulty() == level) questions.add(q);
            }

            if (questions.isEmpty()) {
                System.out.println("There are no " + level + " questions in questions.txt yet.");
                return;
            }
            System.out.println("\n" + level + " questions available: " + questions.size());
        }

        int count = readNumber(sc, "How many questions do you want? (1-" + questions.size() + "): ", 1, questions.size());

        // Pick the questions once, so both players get the same set
        List<Question> pool = new ArrayList<>(questions);
        Collections.shuffle(pool);
        List<Question> selected = new ArrayList<>(pool.subList(0, count));

        List<PlayerResult> results = new ArrayList<>();
        List<Question> previousOrder = null;

        for (int p = 0; p < players; p++) {
            if (players == 2) {
                System.out.print("\n" + names[p] + ", press Enter when you are ready to start...");
                sc.nextLine();
            } else {
                System.out.println("\nYour score is shown at the end.\n");
            }

            // Each player gets the same questions in their own shuffled order
            List<Question> order = new ArrayList<>(selected);
            Collections.shuffle(order);
            if (previousOrder != null && order.size() > 1) {
                while (order.equals(previousOrder)) {
                    Collections.shuffle(order);
                }
            }
            previousOrder = order;

            Map<Question, Integer> answers = playRound(sc, order);
            results.add(new PlayerResult(names[p], answers, calculateScore(answers)));

            if (players == 2 && p == 0) {
                clearScreen();
            }
        }

        // Scores
        if (players == 1) {
            PlayerResult r = results.get(0);
            showScore("SCORE", r.score, count);
        } else {
            System.out.println("\n=== Final Scores ===");
            for (PlayerResult r : results) {
                showScore(r.name, r.score, count);
            }
            PlayerResult a = results.get(0);
            PlayerResult b = results.get(1);
            if (a.score == b.score) {
                System.out.println("\nIt's a tie!");
            } else {
                PlayerResult winner = a.score > b.score ? a : b;
                System.out.println("\n" + BOLD + "Winner: " + winner.name + RESET);
            }
        }

        // One review choice for everyone, since the questions are the same
        System.out.println("\nWhat do you want to see?");
        System.out.println("  1. Nothing more");
        System.out.println("  2. Review wrong answers only");
        System.out.println("  3. Review all questions");
        int choice = readNumber(sc, "Your choice (1-3): ", 1, 3);

        if (choice == 2) {
            showReview(selected, results, true);
        } else if (choice == 3) {
            showReview(selected, results, false);
        }
    }

    // Asks all the questions for one player and returns their answers
    private static Map<Question, Integer> playRound(Scanner sc, List<Question> order) {
        Map<Question, Integer> answers = new LinkedHashMap<>();

        for (int i = 0; i < order.size(); i++) {
            Question q = order.get(i);
            System.out.println("Q" + (i + 1) + "/" + order.size() + ": " + q.getText());
            String[] opts = q.getOptions();
            for (int j = 0; j < opts.length; j++) {
                System.out.println("  " + (j + 1) + ". " + opts[j]);
            }
            answers.put(q, readNumber(sc, "Your answer (1-4): ", 1, 4));
            System.out.println();
        }
        return answers;
    }

    private static int calculateScore(Map<Question, Integer> answers) {
        int score = 0;
        for (Map.Entry<Question, Integer> e : answers.entrySet()) {
            if (e.getKey().isCorrect(e.getValue())) score++;
        }
        return score;
    }

    // Boxed score. Colour depends on the percentage.
    private static void showScore(String label, int score, int total) {
        int percent = score * 100 / total;
        String colour = percent >= 70 ? GREEN : (percent >= 40 ? YELLOW : RED);

        String line = "  " + label + ": " + score + " / " + total + "  (" + percent + "%)  ";
        String border = "=".repeat(line.length());

        System.out.println();
        System.out.println(colour + BOLD + border);
        System.out.println(line);
        System.out.println(border + RESET);
    }

    // One list for everyone: each question, the correct answer, and what each player picked
    private static void showReview(List<Question> selected, List<PlayerResult> results, boolean wrongOnly) {
        System.out.println("\n=== " + (wrongOnly ? "Wrong answers" : "All questions") + " ===");
        int shown = 0;

        for (Question q : selected) {
            boolean anyWrong = false;
            for (PlayerResult r : results) {
                if (!q.isCorrect(r.answers.get(q))) anyWrong = true;
            }
            if (wrongOnly && !anyWrong) continue;

            shown++;
            System.out.println("Q" + shown + ": " + q.getText());
            System.out.println("  " + GREEN + "Correct answer: " + q.getCorrectAnswerText() + RESET);
            for (PlayerResult r : results) {
                int picked = r.answers.get(q);
                boolean right = q.isCorrect(picked);
                String colour = right ? GREEN : RED;
                System.out.println("  " + colour + r.name + ": " + q.getOptions()[picked - 1]
                        + (right ? "  [correct]" : "  [wrong]") + RESET);
            }
        }

        if (shown == 0) {
            System.out.println(GREEN + "No wrong answers, everything was right!" + RESET);
        }
    }

    // Pushes the previous player's screen out of view
    private static void clearScreen() {
        System.out.println("\n".repeat(50));
    }

    private static String readName(Scanner sc, String prompt, String fallback) {
        System.out.print(prompt);
        String name = sc.nextLine().trim();
        return name.isEmpty() ? fallback : name;
    }

    // Keeps asking until the user types a whole number between min and max
    private static int readNumber(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                int n = Integer.parseInt(line);
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException e) {
                // fall through to the message below
            }
            System.out.println("Enter a number between " + min + " and " + max + ".");
        }
    }
}