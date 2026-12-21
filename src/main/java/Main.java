import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;

public class Main {

    private static final int WIDTH = 80;
    private static final int WRAP_AT = 60;
    private static final String QUESTIONS_FILE = "questions.txt";
    private static final Random RNG = new Random();

    // ANSI colours (supported in IntelliJ's Run window)
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String DIM = "\u001B[2m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";
    private static final String MAGENTA = "\u001B[35m";

    private record AnswerRecord(int choice, boolean doubled) {}

    private record PlayerResult(
            String name,
            Map<Question, AnswerRecord> answers,
            int correctCount,
            int points,
            int bestStreak,
            long elapsedMillis
    ) {}

    private record GameSetup(String[] playerNames, List<Question> availableQuestions, boolean instantFeedback) {}

    private static final class Lifelines {
        boolean fiftyFifty = true;
        boolean crowdPoll = true;
        boolean doubleDown = true;

        boolean anyLeft() {
            return fiftyFifty || crowdPoll || doubleDown;
        }

        String summary() {
            List<String> available = new ArrayList<>();
            if (fiftyFifty) available.add("50/50");
            if (crowdPoll) available.add("Crowd");
            if (doubleDown) available.add("2x");
            return available.isEmpty() ? "none" : String.join(" | ", available);
        }
    }

    public static void main(String[] args) {
        List<Question> questions = loadQuestions(QUESTIONS_FILE);
        if (questions == null) {
            return;
        }

        try (Scanner sc = new Scanner(System.in)) {
            showWelcome();
            printBlock(List.of("1. START", "2. EXIT"));
            int first = readNumber(sc, "Your choice (1-2): ", 1, 2);

            if (first == 1) {
                boolean playAgain;
                do {
                    playGame(sc, questions);

                    System.out.println();
                    printBlock(List.of("1. PLAY ANOTHER", "2. EXIT"));
                    playAgain = readNumber(sc, "Your choice (1-2): ", 1, 2) == 1;
                    if (playAgain) {
                        System.out.println();
                    }
                } while (playAgain);
            }
        }

        System.out.println();
        printCentered("Thanks for playing. Bye!", CYAN);
        System.out.println();
    }

    private static List<Question> loadQuestions(String path) {
        try {
            List<Question> questions = QuestionLoader.load(path);
            if (questions.isEmpty()) {
                System.out.println("No valid questions found in " + path);
                return null;
            }
            return questions;
        } catch (IOException e) {
            System.out.println("Could not read " + path + ": " + e.getMessage());
            return null;
        }
    }

    private static void showWelcome() {
        System.out.println();
        printBox("WELCOME TO THE CONSOLE QUIZ", CYAN + BOLD);
        System.out.println();
        printCentered("Solo or head-to-head  •  Streaks  •  Lifelines  •  Speed tiebreaker", DIM);
        System.out.println();
    }

    private static void playGame(Scanner sc, List<Question> allQuestions) {
        printCentered("=== New Game ===", BOLD);
        System.out.println();

        GameSetup setup = configureGame(sc, allQuestions);
        if (setup == null) {
            return;
        }

        List<Question> available = setup.availableQuestions();
        int count = readNumber(
                sc,
                "How many questions do you want? (1-" + available.size() + "): ",
                1,
                available.size()
        );

        List<Question> selected = pickRandomQuestions(available, count);
        List<PlayerResult> results = runTurns(sc, setup, selected);

        showFinalScores(results, count);
        promptReview(sc, selected, results);
    }

    private static GameSetup configureGame(Scanner sc, List<Question> allQuestions) {
        int playerCount = readNumber(sc, "How many players? (1-2): ", 1, 2);

        if (playerCount == 2) {
            String[] names = new String[2];
            for (int i = 0; i < 2; i++) {
                names[i] = readName(sc, "Player " + (i + 1) + " name: ", "Player " + (i + 1));
            }
            System.out.println();
            printCentered("Questions available: " + allQuestions.size());
            // Keep 2-player turns spoiler-free by revealing at the end
            return new GameSetup(names, allQuestions, false);
        }

        System.out.println();
        printCentered("Choose difficulty:");
        Difficulty[] levels = Difficulty.values();
        List<String> difficultyOptions = new ArrayList<>();
        for (int i = 0; i < levels.length; i++) {
            difficultyOptions.add((i + 1) + ". " + levels[i]);
        }
        printBlock(difficultyOptions);

        Difficulty level = levels[readNumber(sc, "Your choice (1-" + levels.length + "): ", 1, levels.length) - 1];
        List<Question> filtered = allQuestions.stream()
                .filter(q -> q.getDifficulty() == level)
                .toList();

        if (filtered.isEmpty()) {
            printCentered("There are no " + level + " questions in " + QUESTIONS_FILE + " yet.", RED);
            return null;
        }

        System.out.println();
        printCentered(level + " questions available: " + filtered.size());

        System.out.println();
        printCentered("Feedback mode:");
        printBlock(List.of("1. Instant feedback + live streaks", "2. Classic (reveal at the end)"));
        boolean instant = readNumber(sc, "Your choice (1-2): ", 1, 2) == 1;

        return new GameSetup(new String[]{"You"}, filtered, instant);
    }

    private static List<Question> pickRandomQuestions(List<Question> pool, int count) {
        List<Question> copy = new ArrayList<>(pool);
        Collections.shuffle(copy);
        return new ArrayList<>(copy.subList(0, count));
    }

    private static List<PlayerResult> runTurns(Scanner sc, GameSetup setup, List<Question> selected) {
        String[] names = setup.playerNames();
        boolean twoPlayers = names.length == 2;
        List<PlayerResult> results = new ArrayList<>();
        List<Question> previousOrder = null;

        for (int p = 0; p < names.length; p++) {
            System.out.println();
            if (twoPlayers) {
                waitForEnter(sc, names[p] + ", press Enter when ready...");
            } else {
                printCentered("Tip: Type 0 during any question to use a lifeline!", MAGENTA);
                waitForEnter(sc, "Press Enter to start...");
            }

            List<Question> order = shuffleDifferentFrom(selected, previousOrder);
            previousOrder = order;

            System.out.println();
            if (twoPlayers) {
                printCentered("--- " + names[p] + "'s turn ---", BOLD);
            }
            countdown();

            PlayerResult result = playRound(sc, names[p], order, setup.instantFeedback());
            results.add(result);

            if (twoPlayers && p == 0) {
                clearScreen();
            }
        }

        return results;
    }

    private static List<Question> shuffleDifferentFrom(List<Question> items, List<Question> previous) {
        List<Question> order = new ArrayList<>(items);
        Collections.shuffle(order);
        if (previous != null && order.size() > 1) {
            while (order.equals(previous)) {
                Collections.shuffle(order);
            }
        }
        return order;
    }

    private static PlayerResult playRound(Scanner sc, String name, List<Question> order, boolean instantFeedback) {
        Map<Question, AnswerRecord> answers = new LinkedHashMap<>();
        Lifelines lifelines = new Lifelines();
        int correct = 0;
        int points = 0;
        int streak = 0;
        int bestStreak = 0;

        long startNanos = System.nanoTime();

        for (int i = 0; i < order.size(); i++) {
            Question q = order.get(i);
            Set<Integer> eliminated = new HashSet<>();
            boolean doubled = false;

            printCentered(progressBar(i + 1, order.size()) + "  " + (i + 1) + "/" + order.size(), CYAN + BOLD);
            String status = "[" + q.getDifficulty() + "]   Lifelines: " + lifelines.summary();
            if (instantFeedback && streak >= 2) {
                status += RESET + "   " + YELLOW + BOLD + "🔥 Streak: " + streak;
            }
            printCentered(status, DIM);
            System.out.println();

            printWrapped(q.getText(), BOLD);
            System.out.println();
            printOptions(q.getOptions(), eliminated);

            int choice = -1;
            while (choice == -1) {
                String prompt = lifelines.anyLeft()
                        ? "Answer (1-" + q.getOptions().length + ", or 0 for lifeline): "
                        : "Answer (1-" + q.getOptions().length + "): ";
                int min = lifelines.anyLeft() ? 0 : 1;
                int input = readNumber(sc, prompt, min, q.getOptions().length);

                if (input == 0) {
                    String action = useLifeline(sc, q, lifelines, eliminated);
                    if ("DOUBLE".equals(action)) {
                        doubled = true;
                    }
                    if (!action.isEmpty()) {
                        printOptions(q.getOptions(), eliminated);
                    }
                    continue;
                }

                if (eliminated.contains(input)) {
                    printCentered("Option " + input + " was eliminated by 50/50!", RED);
                    continue;
                }
                choice = input;
            }

            answers.put(q, new AnswerRecord(choice, doubled));
            boolean right = q.isCorrect(choice);

            if (right) {
                correct++;
                streak++;
                bestStreak = Math.max(bestStreak, streak);
                points += doubled ? 2 : 1;
            } else {
                streak = 0;
                points -= doubled ? 1 : 0;
            }

            if (instantFeedback) {
                if (right) {
                    String hype = switch (streak) {
                        case 1 -> "Spot on!";
                        case 2 -> "Nice! 2 in a row!";
                        case 3 -> "🔥 Hat-trick! 3-streak!";
                        default -> "🔥 UNSTOPPABLE! " + streak + " in a row!";
                    };
                    printCentered("✔ " + hype + (doubled ? " (+2 pts)" : ""), GREEN + BOLD);
                } else {
                    printCentered("✘ Nope! Correct: " + q.getCorrectAnswerText() + (doubled ? " (-1 pt)" : ""), RED + BOLD);
                }
                pause(650);
            }
            System.out.println();
        }

        long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000L;
        return new PlayerResult(name, answers, correct, points, bestStreak, elapsedMillis);
    }

    private static String useLifeline(Scanner sc, Question q, Lifelines lifelines, Set<Integer> eliminated) {
        List<String> menu = new ArrayList<>();
        List<String> keys = new ArrayList<>();

        if (lifelines.fiftyFifty) {
            keys.add("50/50");
            menu.add(keys.size() + ". 50/50  (remove 2 wrong options)");
        }
        if (lifelines.crowdPoll) {
            keys.add("CROWD");
            menu.add(keys.size() + ". Crowd Poll  (simulated audience vote)");
        }
        if (lifelines.doubleDown) {
            keys.add("DOUBLE");
            menu.add(keys.size() + ". Double-Down 2x  (+2 right / -1 wrong)");
        }
        menu.add((keys.size() + 1) + ". Cancel");

        System.out.println();
        printCentered("Choose a lifeline:", MAGENTA + BOLD);
        printBlock(menu);
        int pick = readNumber(sc, "Choice (1-" + menu.size() + "): ", 1, menu.size());

        if (pick > keys.size()) {
            System.out.println();
            return "";
        }

        String chosen = keys.get(pick - 1);
        System.out.println();
        switch (chosen) {
            case "50/50" -> {
                lifelines.fiftyFifty = false;
                List<Integer> wrong = new ArrayList<>();
                for (int j = 0; j < q.getOptions().length; j++) {
                    if (!q.isCorrect(j + 1)) {
                        wrong.add(j + 1);
                    }
                }
                Collections.shuffle(wrong);
                int toRemove = Math.min(2, wrong.size());
                for (int k = 0; k < toRemove; k++) {
                    eliminated.add(wrong.get(k));
                }
                printCentered("50/50 activated — 2 wrong options eliminated!", MAGENTA + BOLD);
            }
            case "CROWD" -> {
                lifelines.crowdPoll = false;
                showCrowdPoll(q, eliminated);
            }
            case "DOUBLE" -> {
                lifelines.doubleDown = false;
                printCentered("2x Double-Down armed! (+2 pts right / -1 pt wrong)", YELLOW + BOLD);
            }
            default -> {}
        }
        System.out.println();
        return chosen;
    }

    private static void showCrowdPoll(Question q, Set<Integer> eliminated) {
        String[] opts = q.getOptions();
        int[] votes = new int[opts.length];
        int baseRight = switch (q.getDifficulty()) {
            case EASY -> 62 + RNG.nextInt(17);
            case MEDIUM -> 44 + RNG.nextInt(21);
            case HARD -> 30 + RNG.nextInt(25);
        };

        int rightIdx = -1;
        List<Integer> activeWrong = new ArrayList<>();
        for (int i = 0; i < opts.length; i++) {
            if (q.isCorrect(i + 1)) {
                rightIdx = i;
            } else if (!eliminated.contains(i + 1)) {
                activeWrong.add(i);
            }
        }

        if (activeWrong.isEmpty()) {
            votes[rightIdx] = 100;
        } else {
            votes[rightIdx] = Math.min(baseRight, 95);
            int remaining = 100 - votes[rightIdx];
            for (int k = 0; k < activeWrong.size(); k++) {
                int share = (k == activeWrong.size() - 1)
                        ? remaining
                        : RNG.nextInt(remaining + 1);
                votes[activeWrong.get(k)] = share;
                remaining -= share;
            }
        }

        printCentered("Crowd Poll Results:", MAGENTA + BOLD);
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < opts.length; i++) {
            if (eliminated.contains(i + 1)) {
                continue;
            }
            int blocks = votes[i] / 5;
            String bar = "█".repeat(blocks) + "░".repeat(20 - blocks);
            lines.add(String.format("%d. %s %3d%%", i + 1, bar, votes[i]));
        }
        printBlock(lines);
    }

    private static void printOptions(String[] opts, Set<Integer> eliminated) {
        List<String> lines = new ArrayList<>(opts.length);
        for (int j = 0; j < opts.length; j++) {
            if (eliminated.contains(j + 1)) {
                lines.add(DIM + (j + 1) + ". [eliminated]" + RESET);
            } else {
                lines.add((j + 1) + ". " + opts[j]);
            }
        }
        printBlock(lines);
    }

    private static void showFinalScores(List<PlayerResult> results, int total) {
        if (results.size() == 1) {
            showScore(results.getFirst(), total);
            return;
        }

        System.out.println();
        printCentered("=== Final Scores ===", BOLD);
        for (PlayerResult r : results) {
            showScore(r, total);
        }

        PlayerResult a = results.getFirst();
        PlayerResult b = results.getLast();

        int bothRight = 0, onlyA = 0, onlyB = 0, bothWrong = 0;
        for (Question q : a.answers().keySet()) {
            boolean aRight = q.isCorrect(a.answers().get(q).choice());
            boolean bRight = q.isCorrect(b.answers().get(q).choice());
            if (aRight && bRight) bothRight++;
            else if (aRight) onlyA++;
            else if (bRight) onlyB++;
            else bothWrong++;
        }

        System.out.println();
        printCentered(String.format(
                "Both right: %d  •  Only %s: %d  •  Only %s: %d  •  Both missed: %d",
                bothRight, a.name(), onlyA, b.name(), onlyB, bothWrong
        ), DIM);

        System.out.println();
        if (a.points() != b.points()) {
            PlayerResult winner = a.points() > b.points() ? a : b;
            printCentered("🏆 Winner: " + winner.name() + " (" + winner.points() + " pts)", GREEN + BOLD);
        } else if (a.elapsedMillis() != b.elapsedMillis()) {
            PlayerResult winner = a.elapsedMillis() < b.elapsedMillis() ? a : b;
            printCentered(
                    "⚡ Tie on points — " + winner.name() + " wins on speed (" + formatTime(winner.elapsedMillis()) + ")!",
                    YELLOW + BOLD
            );
        } else {
            printCentered("🤝 Dead heat! Exact tie on points and time!", YELLOW + BOLD);
        }
    }

    private static void showScore(PlayerResult r, int total) {
        int percent = Math.round(r.correctCount() * 100f / total);
        String colour = percent >= 70 ? GREEN : (percent >= 40 ? YELLOW : RED);
        String rank = rankTitle(percent);

        String line = r.name() + ": " + r.correctCount() + "/" + total
                + " (" + percent + "%)  •  " + r.points() + " pts";
        String stats = "Rank: " + rank
                + "  •  Best streak: " + r.bestStreak()
                + "  •  Time: " + formatTime(r.elapsedMillis())
                + String.format(" (%.1fs/q)", r.elapsedMillis() / 1000.0 / total);

        System.out.println();
        printBox(line, colour + BOLD);
        printCentered(stats, DIM);
    }

    private static String rankTitle(int percent) {
        if (percent == 100) return "Quiz Legend";
        if (percent >= 80) return "Sharp Shooter";
        if (percent >= 60) return "Solid Run";
        if (percent >= 40) return "Getting There";
        return "Warming Up";
    }

    private static String formatTime(long millis) {
        long totalSec = Math.round(millis / 1000.0);
        long mins = totalSec / 60;
        long secs = totalSec % 60;
        return mins > 0 ? String.format("%dm %02ds", mins, secs) : secs + "s";
    }

    private static String progressBar(int current, int total) {
        int width = 16;
        int filled = Math.round(current * (float) width / total);
        return "[" + "█".repeat(filled) + "░".repeat(width - filled) + "]";
    }

    private static void countdown() {
        for (int i = 3; i >= 1; i--) {
            printCentered(i + "...", CYAN + BOLD);
            pause(350);
        }
        printCentered("GO!", GREEN + BOLD);
        pause(250);
        System.out.println();
    }

    private static void promptReview(Scanner sc, List<Question> selected, List<PlayerResult> results) {
        System.out.println();
        printCentered("What do you want to see?");
        printBlock(List.of(
                "1. Nothing more",
                "2. Review wrong answers only",
                "3. Review all questions"
        ));
        int choice = readNumber(sc, "Your choice (1-3): ", 1, 3);

        if (choice == 2) {
            showReview(selected, results, true);
        } else if (choice == 3) {
            showReview(selected, results, false);
        }
    }

    private static void showReview(List<Question> selected, List<PlayerResult> results, boolean wrongOnly) {
        System.out.println();
        printCentered("=== " + (wrongOnly ? "Wrong answers" : "All questions") + " ===", BOLD);
        int shown = 0;

        for (int i = 0; i < selected.size(); i++) {
            Question q = selected.get(i);
            boolean anyWrong = results.stream()
                    .anyMatch(r -> !q.isCorrect(r.answers().get(q).choice()));

            if (wrongOnly && !anyWrong) {
                continue;
            }

            shown++;
            System.out.println();
            printWrapped("Q" + (i + 1) + ": " + q.getText(), BOLD);
            printWrapped("Correct answer: " + q.getCorrectAnswerText(), GREEN);
            for (PlayerResult r : results) {
                AnswerRecord rec = r.answers().get(q);
                boolean right = q.isCorrect(rec.choice());
                String badge = (rec.doubled() ? " [2x]" : "") + (right ? "  [✔]" : "  [✘]");
                printWrapped(r.name() + ": " + q.getOptions()[rec.choice() - 1] + badge, right ? GREEN : RED);
            }
        }

        if (shown == 0) {
            System.out.println();
            printCentered("No wrong answers, everything was right!", GREEN + BOLD);
        }
    }

    // ---------- layout helpers ----------

    private static String pad(int n) {
        return " ".repeat(Math.max(0, n));
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void printPrompt(String prompt) {
        System.out.print(pad((WIDTH - visibleLength(prompt)) / 2) + prompt);
    }

    private static void printBox(String text, String colour) {
        String inner = "   " + text + "   ";
        String bar = "═".repeat(visibleLength(inner));
        printCentered("╔" + bar + "╗", colour);
        printCentered("║" + inner + "║", colour);
        printCentered("╚" + bar + "╝", colour);
    }

    private static void printCentered(String text) {
        printCentered(text, "");
    }

    private static void printCentered(String text, String colour) {
        String indent = pad((WIDTH - visibleLength(text)) / 2);
        if (colour.isEmpty()) {
            System.out.println(indent + text);
        } else {
            System.out.println(indent + colour + text + RESET);
        }
    }

    private static void printWrapped(String text, String colour) {
        for (String line : wrap(text, WRAP_AT)) {
            printCentered(line, colour);
        }
    }

    private static void printBlock(List<String> lines) {
        int longest = lines.stream().mapToInt(Main::visibleLength).max().orElse(0);
        String indent = pad((WIDTH - longest) / 2);
        for (String line : lines) {
            System.out.println(indent + line);
        }
    }

    // Strips ANSI escape codes when measuring visual width for centering
    private static int visibleLength(String s) {
        return s.replaceAll("\\u001B\\[[;\\d]*m", "").length();
    }

    private static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return lines;
        }

        StringBuilder current = new StringBuilder();
        for (String word : trimmed.split("\\s+")) {
            if (current.length() > 0 && current.length() + 1 + word.length() > width) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(word);
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static void clearScreen() {
        System.out.println("\n".repeat(50));
    }

    // ---------- input helpers ----------

    private static void waitForEnter(Scanner sc, String prompt) {
        printPrompt(prompt);
        sc.nextLine();
    }

    private static String readName(Scanner sc, String prompt, String fallback) {
        printPrompt(prompt);
        String name = sc.nextLine().trim();
        return name.isEmpty() ? fallback : name;
    }

    private static int readNumber(Scanner sc, String prompt, int min, int max) {
        while (true) {
            printPrompt(prompt);
            String line = sc.nextLine().trim();
            try {
                int n = Integer.parseInt(line);
                if (n >= min && n <= max) {
                    return n;
                }
            } catch (NumberFormatException ignored) {
                // Fall through to error message
            }
            printCentered("Enter a number between " + min + " and " + max + ".", RED);
        }
    }
}