package com.example.readaloudkeyboard;

import android.inputmethodservice.Keyboard;
import android.inputmethodservice.InputMethodService;
import android.inputmethodservice.KeyboardView;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import java.util.Locale;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.ArrayList;

public class MyInputMethodService extends InputMethodService
        implements KeyboardView.OnKeyboardActionListener, TextToSpeech.OnInitListener {

    private static final int KEYCODE_SWITCH = Keyboard.KEYCODE_MODE_CHANGE; // -2

    private View candidatesView;
    private LinearLayout candidateContainer;
    private String currentWord = "";

    private static final int KEYCODE_SELECT_ALL = 1001;
    private static final int KEYCODE_READ_ALOUD = 1002;

    private KeyboardView keyboardView;
    private Keyboard currentKeyboard;
    private Keyboard qwertyKeyboard;
    private Keyboard symbolsKeyboard;

    private TextToSpeech textToSpeech;
    private boolean capsLock = false;
    private boolean isUpperCase = false;

    @Override
    public void onCreate() {
        super.onCreate();
        textToSpeech = new TextToSpeech(this, this);
    }

    private void switchToSymbolsKeyboard() {
        if (keyboardView != null && symbolsKeyboard != null) {
            currentKeyboard = symbolsKeyboard;
            keyboardView.setKeyboard(symbolsKeyboard);
            keyboardView.setShifted(isUpperCase);
        }
    }

    private void switchToQwertyKeyboard() {
        if (keyboardView != null && qwertyKeyboard != null) {
            currentKeyboard = qwertyKeyboard;
            keyboardView.setKeyboard(qwertyKeyboard);
            keyboardView.setShifted(isUpperCase);
        }
    }
    @Override
    public View onCreateInputView() {
        keyboardView = (KeyboardView) getLayoutInflater().inflate(R.layout.keyboard_view, null);

        // Create keyboards
        qwertyKeyboard = new Keyboard(this, R.xml.qwerty);
        symbolsKeyboard = new Keyboard(this, R.xml.symbols); // We'll create this
        currentKeyboard = qwertyKeyboard;

        keyboardView.setKeyboard(currentKeyboard);
        keyboardView.setOnKeyboardActionListener(this);
        keyboardView.setPreviewEnabled(true);

        return keyboardView;
    }

    @Override
    public void onKey(int primaryCode, int[] keyCodes) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;

        switch (primaryCode) {
            case KEYCODE_SELECT_ALL:
                selectAllText(ic);
                break;
            case KEYCODE_READ_ALOUD:
                readAloudText(ic);
                break;
            case Keyboard.KEYCODE_DELETE:
                handleBackspace(ic);
                break;
            case Keyboard.KEYCODE_SHIFT:
                handleShift();
                break;
            case Keyboard.KEYCODE_MODE_CHANGE:  // covers your “?123” key
                switchToSymbolsKeyboard();
                break;
            case /* your custom back-code, e.g. */ -3:
                switchToQwertyKeyboard();
                break;
            case 10: // Enter
                ic.commitText("\n", 1);
                break;
            case 32: // Space
                ic.commitText(" ", 1);
                handleSpace();
                break;
            default:
                handleCharacter(primaryCode, ic);
                break;
        }
    }


    private void updateSuggestions(String word) {
        List<String> suggestions = new ArrayList<>();
        if (word.length() > 0) {
            if ("hello".startsWith(word)) suggestions.add("hello");
            if ("how".startsWith(word)) suggestions.add("how");
            if ("house".startsWith(word)) suggestions.add("house");
        }
        showSuggestions(suggestions);
    }

    private void handleCharacter(int primaryCode, InputConnection ic) {
        char code = (char) primaryCode;
        if (Character.isLetter(code)) {
            currentWord += code;
        } else if (primaryCode == ' ' || primaryCode == '\n') {
            currentWord = "";
        }
        ic.commitText(String.valueOf(code), 1);

        updateSuggestions(currentWord);

        if (!capsLock && isUpperCase) {
            isUpperCase = false;
            keyboardView.setShifted(false);
        }
    }

    private void updateShiftKeyState() {
        if (keyboardView != null) {
            // This will reapply the shifted state so the shift key highlight updates
            keyboardView.setShifted(isUpperCase);
        }
    }


    private void handleBackspace(InputConnection ic) {
        CharSequence selectedText = ic.getSelectedText(0);
        if (currentWord.length() > 0) {
            currentWord = currentWord.substring(0, currentWord.length() - 1);
        }
        updateSuggestions(currentWord);

        if (selectedText == null || selectedText.length() == 0) {
            ic.deleteSurroundingText(1, 0);
        } else {
            ic.commitText("", 1);
        }
    }


    @Override
    public View onCreateCandidatesView() {
        candidatesView = getLayoutInflater().inflate(R.layout.candidates_view, null);
        candidateContainer = candidatesView.findViewById(R.id.candidate_container);
        return candidatesView;
    }


    private void showSuggestions(List<String> suggestions) {
        if (candidateContainer == null) return;

        candidateContainer.removeAllViews();

        for (String suggestion : suggestions) {
            TextView suggestionView = new TextView(this);
            suggestionView.setText(suggestion);
            suggestionView.setTextColor(Color.BLACK);
            suggestionView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            suggestionView.setPadding(30, 10, 30, 10);
            suggestionView.setGravity(Gravity.CENTER);
            suggestionView.setBackgroundResource(android.R.drawable.btn_default);

            suggestionView.setOnClickListener(v -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) {
                    ic.commitText(suggestion, 1);
                }
            });

            candidateContainer.addView(suggestionView);
        }

        setCandidatesViewShown(!suggestions.isEmpty());
    }


    private void handleShift() {
        if (isUpperCase) {
            capsLock = !capsLock;
            if (!capsLock) {
                isUpperCase = false;
            }
        } else {
            isUpperCase = true;
        }
        keyboardView.setShifted(isUpperCase);
        updateShiftKeyState();
    }

    private void handleSpace() {
        // Auto-correct functionality could go here
        // Reset shift state after space (unless caps lock)
        if (!capsLock && isUpperCase) {
            isUpperCase = false;
            keyboardView.setShifted(false);
        }
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech.setLanguage(Locale.getDefault());
        }
    }


    private void selectAllText(InputConnection ic) {
        CharSequence allText = ic.getExtractedText(new ExtractedTextRequest(), 0).text;
        if (allText != null) {
            ic.setSelection(0, allText.length());
        }
    }

    private void readAloudText(InputConnection ic) {
        CharSequence selectedText = ic.getSelectedText(0);
        if (selectedText == null || selectedText.length() == 0) {
            ExtractedTextRequest req = new ExtractedTextRequest();
            ExtractedText extracted = ic.getExtractedText(req, 0);
            if (extracted != null) {
                selectedText = extracted.text;
            }
        }
        if (selectedText != null && selectedText.length() > 0 && textToSpeech != null) {
            textToSpeech.speak(selectedText.toString(), TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    @Override
    public void onDestroy() {
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public void onPress(int primaryCode) {
        // Optional: action when key is pressed
    }

    @Override
    public void onRelease(int primaryCode) {
        // Optional: action when key is released
    }

    @Override
    public void onText(CharSequence text) {
        // Optional: handle inputting text
    }

    @Override
    public void swipeLeft() {
        // Optional: handle swipe left action
    }

    @Override
    public void swipeRight() {
        // Optional: handle swipe right action
    }

    @Override
    public void swipeDown() {
        // Optional: handle swipe down action
    }

    @Override
    public void swipeUp() {
        // Optional: handle swipe up action
    }

}
