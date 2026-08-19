package com.example.calculadoramoderna;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // --- Chaves para Restauração de Estado ---
    private static final String KEY_CURRENT_INPUT = "KEY_CURRENT_INPUT";
    private static final String KEY_FIRST_OPERAND = "KEY_FIRST_OPERAND";
    private static final String KEY_OPERATOR = "KEY_OPERATOR";
    private static final String KEY_IS_NEW_OP = "KEY_IS_NEW_OP";
    private static final String KEY_EXPRESSION = "KEY_EXPRESSION";

    // --- Componentes Visuais ---
    private TextView tvDisplay;
    private TextView tvExpression;

    // --- Estado Interno da Calculadora ---
    private String currentInput = "0";
    private Double firstOperand = null;
    private String currentOperator = null;
    private boolean isNewOperation = true;
    private String expressionText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();

        // Restauração em caso de rotação de tela
        if (savedInstanceState != null) {
            currentInput = savedInstanceState.getString(KEY_CURRENT_INPUT, "0");
            expressionText = savedInstanceState.getString(KEY_EXPRESSION, "");
            currentOperator = savedInstanceState.getString(KEY_OPERATOR, null);
            isNewOperation = savedInstanceState.getBoolean(KEY_IS_NEW_OP, true);
            if (savedInstanceState.containsKey(KEY_FIRST_OPERAND)) {
                firstOperand = savedInstanceState.getDouble(KEY_FIRST_OPERAND);
            }
        }

        updateDisplay();
    }

    private void initViews() {
        tvDisplay = findViewById(R.id.tvDisplay);
        tvExpression = findViewById(R.id.tvExpression);
    }

    private void setupListeners() {
        // Dígitos Numéricos
        int[] digitButtonIds = {
                R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
                R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        };

        for (int id : digitButtonIds) {
            Button btn = findViewById(id);
            btn.setOnClickListener(v -> onDigitPressed(((Button) v).getText().toString()));
        }

        // Ponto / Separador Decimal
        findViewById(R.id.btnDot).setOnClickListener(v -> onDotPressed());

        // Operações Básicas
        findViewById(R.id.btnAdd).setOnClickListener(v -> onOperatorPressed("+"));
        findViewById(R.id.btnSubtract).setOnClickListener(v -> onOperatorPressed("−"));
        findViewById(R.id.btnMultiply).setOnClickListener(v -> onOperatorPressed("×"));
        findViewById(R.id.btnDivide).setOnClickListener(v -> onOperatorPressed("÷"));

        // Funções Especiais
        findViewById(R.id.btnClear).setOnClickListener(v -> onClearPressed());
        findViewById(R.id.btnPlusMinus).setOnClickListener(v -> onPlusMinusPressed());
        findViewById(R.id.btnPercent).setOnClickListener(v -> onPercentPressed());
        findViewById(R.id.btnEquals).setOnClickListener(v -> onEqualsPressed());
    }

    private void onDigitPressed(String digit) {
        if (isNewOperation || currentInput.equals("0")) {
            currentInput = digit;
            isNewOperation = false;
        } else {
            // Limite de segurança de 12 dígitos para evitar quebras visuais
            if (currentInput.replace(".", "").replace("-", "").length() < 12) {
                currentInput += digit;
            }
        }
        updateDisplay();
    }

    private void onDotPressed() {
        if (isNewOperation) {
            currentInput = "0.";
            isNewOperation = false;
        } else if (!currentInput.contains(".")) {
            currentInput += ".";
        }
        updateDisplay();
    }

    private void onOperatorPressed(String operator) {
        try {
            double currentValue = Double.parseDouble(currentInput);

            if (firstOperand != null && !isNewOperation) {
                // Realiza a conta pendente em cascata
                double result = calculate(firstOperand, currentValue, currentOperator);
                firstOperand = result;
                currentInput = formatNumber(result);
            } else {
                firstOperand = currentValue;
            }

            currentOperator = operator;
            expressionText = formatNumber(firstOperand) + " " + currentOperator;
            isNewOperation = true;
            updateDisplay();
        } catch (NumberFormatException e) {
            handleError();
        }
    }

    private void onEqualsPressed() {
        if (firstOperand == null || currentOperator == null) {
            return;
        }

        try {
            double secondOperand = Double.parseDouble(currentInput);

            // Blindagem contra Divisão por Zero
            if (currentOperator.equals("÷") && secondOperand == 0.0) {
                Toast.makeText(this, R.string.error_division_by_zero, Toast.LENGTH_SHORT).show();
                onClearPressed();
                return;
            }

            double result = calculate(firstOperand, secondOperand, currentOperator);
            expressionText = formatNumber(firstOperand) + " " + currentOperator + " " + formatNumber(secondOperand) + " =";
            currentInput = formatNumber(result);
            firstOperand = null;
            currentOperator = null;
            isNewOperation = true;
            updateDisplay();

        } catch (Exception e) {
            handleError();
        }
    }

    private double calculate(double op1, double op2, String operator) {
        switch (operator) {
            case "+": return op1 + op2;
            case "−": return op1 - op2;
            case "×": return op1 * op2;
            case "÷": return op1 / op2;
            default: return op2;
        }
    }

    private void onClearPressed() {
        currentInput = "0";
        firstOperand = null;
        currentOperator = null;
        expressionText = "";
        isNewOperation = true;
        updateDisplay();
    }

    private void onPlusMinusPressed() {
        try {
            double val = Double.parseDouble(currentInput);
            if (val != 0) {
                val = -val;
                currentInput = formatNumber(val);
                updateDisplay();
            }
        } catch (NumberFormatException ignored) {}
    }

    private void onPercentPressed() {
        try {
            double val = Double.parseDouble(currentInput);
            val = val / 100.0;
            currentInput = formatNumber(val);
            updateDisplay();
        } catch (NumberFormatException ignored) {}
    }

    private void handleError() {
        currentInput = getString(R.string.error_generic);
        expressionText = "";
        firstOperand = null;
        currentOperator = null;
        isNewOperation = true;
        updateDisplay();
    }

    /**
     * Formata o número removendo casas decimais desnecessárias (ex: 5.0 -> "5").
     */
    private String formatNumber(double number) {
        if (Double.isInfinite(number) || Double.isNaN(number)) {
            return getString(R.string.error_generic);
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat df = new DecimalFormat("#.########", symbols);
        return df.format(number);
    }

    private void updateDisplay() {
        tvDisplay.setText(currentInput);
        tvExpression.setText(expressionText);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_CURRENT_INPUT, currentInput);
        outState.putString(KEY_EXPRESSION, expressionText);
        outState.putString(KEY_OPERATOR, currentOperator);
        outState.putBoolean(KEY_IS_NEW_OP, isNewOperation);
        if (firstOperand != null) {
            outState.putDouble(KEY_FIRST_OPERAND, firstOperand);
        }
    }
}