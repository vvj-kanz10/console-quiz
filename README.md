# Console Quiz

A console-based MCQ quiz game built with **Java (JDK 21)**. Play solo with difficulty levels and live streaks, or go head-to-head with a friend on the same computer with a speed tiebreaker.

## Features

- **File-based question bank**: Questions are loaded from `questions.txt`, so you can add or edit questions without touching the code.
- **Single-player mode**: Pick `EASY`, `MEDIUM`, or `HARD`, choose how many questions to play, and pick between **instant feedback** (with live streaks) or **classic mode** (reveal at the end).
- **2-player mode**: Both players get the exact same set of questions in different shuffled orders. After Player 1 finishes, the screen clears for Player 2. At the end, you get a head-to-head breakdown (both right, only P1, only P2, both missed) and a winner.
- **3 lifelines per player** (press `0` during any question, once each per game):
  - **50/50** — eliminates 2 wrong options
  - **Crowd Poll** — simulated audience vote bar (stronger on `EASY`, trickier on `HARD`)
  - **2x Double-Down** — gamble the current question for `+2` points if right or `-1` point if wrong
- **Streaks & rank titles**: Tracks current and best streaks and awards a rank at the end (`Quiz Legend`, `Sharp Shooter`, `Solid Run`, `Getting There`, or `Warming Up`).
- **Timer & speed tiebreaker**: Tracks total time and average seconds per question. In 2-player mode, ties on points are broken by who finished faster.
- **Clean console UI**: Unicode box-drawing banners, colour-coded score cards, progress bars (`[████████░░░░░░░░]`), a `3... 2... 1... GO!` countdown, and flexible post-game review (wrong answers only or all questions).

## How to run

Requires **JDK 21**.

### IntelliJ IDEA
1. Clone the repo:
   ```bash
   git clone [https://github.com/vvj-kanz10/console-quiz.git](https://github.com/vvj-kanz10/console-quiz.git)

```

2. Open the project folder in IntelliJ IDEA as a Maven project.
3. Run `Main.java` (ANSI colours and Unicode boxes render natively in IntelliJ's Run window).

### Terminal

Run from the project root so `questions.txt` is found:

```bash
javac -d out src/main/java/*.java
java -cp out Main

```

## Controls

| Input | Action |
| --- | --- |
| `1`–`4` (or option count) | Select menu item or answer |
| `0` | Open the lifelines menu during a question |
| `Enter` | Start your turn when prompted |

## Adding questions

Add one question per line in `questions.txt`:

```text
question|option1|option2|option3|option4|correct option number|difficulty

```

* `difficulty` is `EASY`, `MEDIUM`, or `HARD` (defaults to `MEDIUM` if omitted).
* Blank or malformed lines are skipped with a warning.

Example:

```text
What does JVM stand for?|Java Virtual Machine|Java Variable Method|Joint Visual Model|Java Verified Module|1|EASY

```

## Project structure

```text
QuizApp
├── pom.xml
├── questions.txt
└── src/main/java
    ├── Main.java            game flow, menus, lifelines, scoring, review
    ├── Question.java        one question, its options, and difficulty
    ├── Difficulty.java      EASY, MEDIUM, HARD
    └── QuestionLoader.java  reads questions.txt
```

```
