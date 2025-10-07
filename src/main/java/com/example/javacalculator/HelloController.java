package com.example.javacalculator;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.MenuItem;
import javax.sound.sampled.*;
import java.util.Stack;
import java.io.File;

public class HelloController {
    @FXML
    private TextField Zadacha;
    @FXML
    private TextField Otvet;

    private StringBuilder expressionBuilder = new StringBuilder();
    private boolean wasEqualsPressed = false;
    private boolean expectingExponent = false;
    private Clip audioClip;
    private boolean isMusicPlaying = false;

    @FXML
    public void initialize() {
        initializeMusic();
    }

    private void initializeMusic() {
        try {
            // ВАША ССЫЛКА НА WAV ФАЙЛ
            String musicPath = "C:\\Users\\user\\OneDrive\\Desktop\\arima-kishou.wav";
            File musicFile = new File(musicPath);

            if (musicFile.exists()) {
                // Загружаем WAV файл
                AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(musicFile);
                audioClip = AudioSystem.getClip();
                audioClip.open(audioInputStream);

                // Настраиваем бесконечное повторение
                audioClip.loop(Clip.LOOP_CONTINUOUSLY);

                // Запускаем музыку
                audioClip.start();
                isMusicPlaying = true;
                System.out.println("Ваша музыка запущена: " + musicPath);

            } else {
                System.out.println("Файл не найден: " + musicPath);
                createFallbackSound();
            }

        } catch (Exception e) {
            System.err.println("Ошибка при загрузке WAV: " + e.getMessage());
            createFallbackSound();
        }
    }

    private void createFallbackSound() {
        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(Clip.class, format);

            audioClip = (Clip) AudioSystem.getLine(info);

            byte[] data = new byte[44100 * 4];
            for (int i = 0; i < data.length; i++) {
                double frequency = 440 + Math.sin(i / 1000.0) * 100;
                double angle = i / (44100.0 / frequency) * 2.0 * Math.PI;
                data[i] = (byte)(Math.sin(angle) * 80);
            }

            audioClip.open(format, data, 0, data.length);
            audioClip.loop(Clip.LOOP_CONTINUOUSLY);
            audioClip.start();
            isMusicPlaying = true;
            System.out.println("Запущена фоновая музыка (запасной вариант)");

        } catch (Exception e) {
            System.err.println("Не удалось создать звук: " + e.getMessage());
        }
    }

    private void stopMusic() {
        if (audioClip != null && audioClip.isRunning()) {
            audioClip.stop();
            audioClip.close();
            isMusicPlaying = false;
            System.out.println("Музыка остановлена");
        }
    }

    private void playMusic() {
        if (audioClip != null && !audioClip.isRunning()) {
            audioClip.start();
            audioClip.loop(Clip.LOOP_CONTINUOUSLY);
            isMusicPlaying = true;
            System.out.println("Музыка запущена");
        } else if (audioClip == null) {
            initializeMusic();
        }
    }

    // ВСЕ ОСТАЛЬНЫЕ МЕТОДЫ КАЛЬКУЛЯТОРА
    @FXML
    protected void ClickOnAction(javafx.event.ActionEvent actionEvent) {
        Button target = (Button) actionEvent.getTarget();
        String buttonText = target.getText();

        if (wasEqualsPressed && !buttonText.equals("=") && !buttonText.equals("C")) {
            expressionBuilder.setLength(0);
            Zadacha.setText("");
            wasEqualsPressed = false;
        }

        switch (buttonText) {
            case "=":
                calculateExpression();
                break;

            case "C":
                expressionBuilder.setLength(0);
                Zadacha.setText("");
                Otvet.setText("");
                wasEqualsPressed = false;
                expectingExponent = false;
                break;

            case "√":
                expressionBuilder.append("√");
                Zadacha.setText(expressionBuilder.toString());
                break;

            case "SIN":
                expressionBuilder.append("sin(");
                Zadacha.setText(expressionBuilder.toString());
                break;

            case "π":
                expressionBuilder.append("π");
                Zadacha.setText(expressionBuilder.toString());
                break;

            case "x^y":
                expressionBuilder.append("^");
                Zadacha.setText(expressionBuilder.toString());
                expectingExponent = true;
                break;

            case "x²":
                if (expressionBuilder.length() > 0) {
                    expressionBuilder.append("^2");
                    Zadacha.setText(expressionBuilder.toString());
                }
                break;

            case "x³":
                if (expressionBuilder.length() > 0) {
                    expressionBuilder.append("^3");
                    Zadacha.setText(expressionBuilder.toString());
                }
                break;

            case "(":
                expressionBuilder.append("(");
                Zadacha.setText(expressionBuilder.toString());
                break;

            case ")":
                expressionBuilder.append(")");
                Zadacha.setText(expressionBuilder.toString());
                break;

            case ",":
                expressionBuilder.append(".");
                Zadacha.setText(expressionBuilder.toString());
                break;

            default:
                expressionBuilder.append(buttonText);
                Zadacha.setText(expressionBuilder.toString());
                break;
        }
    }

    @FXML
    protected void ClickOnNumber(javafx.event.ActionEvent actionEvent) {
        Button target = (Button) actionEvent.getTarget();
        String number = target.getText();

        if (wasEqualsPressed) {
            expressionBuilder.setLength(0);
            Zadacha.setText("");
            wasEqualsPressed = false;
            expectingExponent = false;
        }

        expressionBuilder.append(number);
        Zadacha.setText(expressionBuilder.toString());

        if (expectingExponent && Character.isDigit(number.charAt(0))) {
            expectingExponent = false;
        }
    }

    private void calculateExpression() {
        try {
            String expression = expressionBuilder.toString();

            if (expression.isEmpty()) {
                showError("Введите выражение!");
                return;
            }

            if (!areParenthesesBalanced(expression)) {
                showError("Несбалансированные скобки! Проверьте ( и )");
                return;
            }

            if (hasInvalidParentheses(expression)) {
                showError("Перед скобкой должен быть оператор (+, -, *, /)!\nПример: 2*(3+4) вместо 2(3+4)");
                return;
            }

            if (hasInvalidExponent(expression)) {
                showError("Некорректное использование степени!\nПример: 2^3 или (2+3)^(4*5)");
                return;
            }

            double result = evaluateExpression(expression);
            if (result == (long) result) {
                Otvet.setText(String.format("%d", (long) result));
            } else {
                Otvet.setText(String.format("%.6f", result).replaceAll("0*$", "").replaceAll("\\.$", ""));
            }
            wasEqualsPressed = true;
            expectingExponent = false;

        } catch (Exception e) {
            showError("Ошибка в выражении: " + e.getMessage());
        }
    }

    private boolean hasInvalidExponent(String expression) {
        expression = expression.replaceAll("\\s+", "");

        for (int i = 0; i < expression.length(); i++) {
            if (expression.charAt(i) == '^') {
                if (i == 0 || i == expression.length() - 1) {
                    return true;
                }

                char before = expression.charAt(i - 1);
                char after = expression.charAt(i + 1);

                if (!Character.isDigit(before) && before != ')' && before != 'π') {
                    return true;
                }

                if (!Character.isDigit(after) && after != '(' && after != '-' && after != 'π') {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean areParenthesesBalanced(String expression) {
        int balance = 0;
        for (char c : expression.toCharArray()) {
            if (c == '(') balance++;
            if (c == ')') balance--;
            if (balance < 0) return false;
        }
        return balance == 0;
    }

    private boolean hasInvalidParentheses(String expression) {
        expression = expression.replaceAll("\\s+", "");

        for (int i = 0; i < expression.length() - 1; i++) {
            char currentChar = expression.charAt(i);
            char nextChar = expression.charAt(i + 1);

            if (Character.isDigit(currentChar) && nextChar == '(') {
                return true;
            }

            if (currentChar == '.' && nextChar == '(') {
                return true;
            }

            if (currentChar == ')' && nextChar == '(') {
                return true;
            }

            if (currentChar == 'π' && nextChar == '(') {
                return true;
            }
        }

        return false;
    }

    private double evaluateExpression(String expression) {
        expression = expression.replaceAll("\\s+", "");
        Stack<Double> numbers = new Stack<>();
        Stack<Character> operators = new Stack<>();

        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);

            if (Character.isDigit(c) || c == '.') {
                StringBuilder numBuilder = new StringBuilder();
                while (i < expression.length() &&
                        (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) {
                    numBuilder.append(expression.charAt(i++));
                }
                i--;
                numbers.push(Double.parseDouble(numBuilder.toString()));
            }
            else if (c == 'π') {
                numbers.push(Math.PI);
            }
            else if (c == '(') {
                operators.push(c);
            }
            else if (c == ')') {
                while (!operators.isEmpty() && operators.peek() != '(') {
                    numbers.push(applyOperation(operators.pop(), numbers.pop(), numbers.pop()));
                }
                if (!operators.isEmpty() && operators.peek() == '(') {
                    operators.pop();
                }
            }
            else if (c == '√') {
                i++;
                if (i < expression.length() && expression.charAt(i) == '(') {
                    i++;
                    StringBuilder numBuilder = new StringBuilder();
                    int parenthesesCount = 1;

                    while (i < expression.length() && parenthesesCount > 0) {
                        if (expression.charAt(i) == '(') parenthesesCount++;
                        else if (expression.charAt(i) == ')') parenthesesCount--;

                        if (parenthesesCount > 0) {
                            numBuilder.append(expression.charAt(i));
                        }
                        i++;
                    }
                    i--;

                    double number = evaluateExpression(numBuilder.toString());
                    numbers.push(Math.sqrt(number));
                } else {
                    StringBuilder numBuilder = new StringBuilder();
                    while (i < expression.length() &&
                            (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) {
                        numBuilder.append(expression.charAt(i++));
                    }
                    i--;

                    double number = Double.parseDouble(numBuilder.toString());
                    numbers.push(Math.sqrt(number));
                }
            }
            else if (isOperator(c)) {
                if (c == '-' && (i == 0 || expression.charAt(i-1) == '(' || isOperator(expression.charAt(i-1)))) {
                    numbers.push(0.0);
                }

                while (!operators.isEmpty() && getPriority(operators.peek()) >= getPriority(c)) {
                    numbers.push(applyOperation(operators.pop(), numbers.pop(), numbers.pop()));
                }
                operators.push(c);
            }
            else if (i + 3 < expression.length() && expression.startsWith("sin(", i)) {
                i += 3;
                StringBuilder argBuilder = new StringBuilder();
                i++;
                int parenthesesCount = 1;

                while (i < expression.length() && parenthesesCount > 0) {
                    if (expression.charAt(i) == '(') parenthesesCount++;
                    else if (expression.charAt(i) == ')') parenthesesCount--;

                    if (parenthesesCount > 0) {
                        argBuilder.append(expression.charAt(i));
                    }
                    i++;
                }
                i--;

                double argument = evaluateExpression(argBuilder.toString());
                numbers.push(Math.sin(Math.toRadians(argument)));
            }
        }

        while (!operators.isEmpty()) {
            if (operators.peek() == '(') {
                operators.pop();
                continue;
            }
            numbers.push(applyOperation(operators.pop(), numbers.pop(), numbers.pop()));
        }

        return numbers.isEmpty() ? 0 : numbers.pop();
    }

    private boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/' || c == '^';
    }

    private int getPriority(char operator) {
        switch (operator) {
            case '+': case '-': return 1;
            case '*': case '/': return 2;
            case '^': return 3;
            default: return 0;
        }
    }

    private double applyOperation(char op, double b, double a) {
        switch (op) {
            case '+': return a + b;
            case '-': return a - b;
            case '*': return a * b;
            case '/':
                if (b == 0) throw new ArithmeticException("Деление на ноль");
                return a / b;
            case '^': return Math.pow(a, b);
            default: throw new IllegalArgumentException("Неизвестный оператор: " + op);
        }
    }

    @FXML
    protected void ClickOnMenu(javafx.event.ActionEvent actionEvent) {
        MenuItem target = (MenuItem) actionEvent.getTarget();
        switch (target.getText()) {
            case "Close":
                stopMusic();
                System.exit(0);
                break;
            case "Delete":
                expressionBuilder.setLength(0);
                Zadacha.setText("");
                Otvet.setText("");
                wasEqualsPressed = false;
                expectingExponent = false;
                break;
            case "Info":
                aboutMe("Меня зовут ГрозаПереломов и ПрезидентШансона и это моя самая лучшая программа\nкоторая рассчитывает всякую ерунду");
                break;
            case "Play Music":
                playMusic();
                break;
            case "Stop Music":
                stopMusic();
                break;
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void aboutMe(String message) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("Обо мне");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}