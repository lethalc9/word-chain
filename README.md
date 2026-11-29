# Word Chain

A small Word Chain game in Java with a Swing GUI. You and the computer take turns
saying English words, and each word must start with the last letter of the previous one.

## Rules

- Each word must start with the last letter of the previous word.
- Words must be real English words (checked against `words.txt`) and can't be repeated.
- You have 3 lives; an invalid word costs one.
- You win when the computer runs out of words.
- **Hint** shows the first letters of a word that fits.

## Running

Requires Java 11 or newer. From this folder:

```
javac WordChain.java
java WordChain
```

`words.txt` must be in the folder you run the game from.

## Word list

`words.txt` is the ENABLE word list (public domain, ~173,000 words).
