# Console Quiz

A console-based MCQ quiz app in Java. Play solo or head-to-head with a friend on the same computer.

## Features

- Questions loaded from a text file (`questions.txt`), so you can add more without touching the code
- Single player: choose EASY, MEDIUM or HARD and get questions from that level
- Choose how many questions you want to play
- 4-option multiple choice, shuffled every game
- Boxed, colour-coded score at the end (green, yellow or red by percentage)
- After the game, choose what to see: just the score, wrong answers only, or all questions with correct answers
- 2-player mode: both players get the same questions in a different shuffled order, then the winner is shown
- Welcome screen, PLAY ANOTHER and EXIT options

## How to run

Requires JDK 21.

1. Clone the repo
2. Open it in IntelliJ IDEA as a Maven project
3. Run `Main.java`

Or from the terminal, inside the project folder:

```
javac -d out src/main/java/*.java
java -cp out Main
```

Run it from the project root so `questions.txt` is found.

## Adding questions

Add one question per line in `questions.txt`:

```
question|option1|option2|option3|option4|correct option number|difficulty
```

Difficulty is EASY, MEDIUM or HARD. If it is left out, the question counts as MEDIUM.

Example:

```
What does JVM stand for?|Java Virtual Machine|Java Variable Method|Joint Visual Model|Java Verified Module|1|EASY
```

Lines that are blank or badly formatted are skipped with a warning.

## Difficulty levels

In single player you pick EASY, MEDIUM or HARD, and the quiz only asks questions tagged with that level. If a level has no questions yet, the game says so and returns to the menu. 2-player mode draws from all levels.

## 2-player mode

Players take turns on the same console. After Player 1 finishes, the screen is pushed out of view and Player 2 starts. Both get the same set of questions, shuffled differently. Scores and the winner are shown once both are done, and a single review list shows each player's answer next to the correct one.

## Project structure

```
QuizApp
├── pom.xml
├── questions.txt
└── src/main/java
    ├── Main.java            game flow, menus, scoring, review
    ├── Question.java        one question, its options and difficulty
    ├── Difficulty.java      EASY, MEDIUM, HARD
    └── QuestionLoader.java  reads questions.txt
```