import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class QuestionLoader {

    // Line format: question|opt1|opt2|opt3|opt4|correctOptionNumber|difficulty
    // The difficulty (EASY, MEDIUM or HARD) is optional. If it is missing, MEDIUM is used.
    public static List<Question> load(String filePath) throws IOException {
        List<Question> questions = new ArrayList<>();
        List<String> lines = Files.readAllLines(Path.of(filePath));
        int untagged = 0;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue; // skip blank lines

            String[] parts = line.split("\\|");
            if (parts.length != 6 && parts.length != 7) {
                System.out.println("Skipping line " + (i + 1) + ": expected 6 or 7 parts, found " + parts.length);
                continue;
            }

            try {
                int correct = Integer.parseInt(parts[5].trim());
                if (correct < 1 || correct > 4) {
                    System.out.println("Skipping line " + (i + 1) + ": correct option must be 1-4");
                    continue;
                }

                Difficulty difficulty = Difficulty.MEDIUM;
                if (parts.length == 7) {
                    difficulty = Difficulty.parse(parts[6]);
                    if (difficulty == null) {
                        System.out.println("Skipping line " + (i + 1) + ": difficulty must be EASY, MEDIUM or HARD");
                        continue;
                    }
                } else {
                    untagged++;
                }

                String[] options = {
                        parts[1].trim(), parts[2].trim(), parts[3].trim(), parts[4].trim()
                };
                questions.add(new Question(parts[0].trim(), options, correct, difficulty));
            } catch (NumberFormatException e) {
                System.out.println("Skipping line " + (i + 1) + ": correct option is not a number");
            }
        }

        if (untagged > 0) {
            System.out.println("Note: " + untagged + " question(s) have no difficulty, treated as MEDIUM.");
        }
        return questions;
    }
}