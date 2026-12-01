package com.pj.kboPj.service;

import java.io.Serializable;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 숫자야구 한 판의 상태. 정답 · 시도 횟수 · 지급 포인트를 서버(세션)에서만 관리한다.
 * 클라이언트는 추측값만 보내고, 판정과 포인트 계산은 이 클래스가 한다.
 */
public class BaseballGame implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Random RANDOM = new SecureRandom();

    private final String answer;
    private int attempts;
    private boolean solved;

    BaseballGame(String answer) {
        this.answer = answer;
    }

    public static BaseballGame newGame() {
        List<Integer> digits = new ArrayList<>();
        for (int i = 0; i <= 9; i++) {
            digits.add(i);
        }
        Collections.shuffle(digits, RANDOM);
        return new BaseballGame("" + digits.get(0) + digits.get(1) + digits.get(2));
    }

    /** 입력 오류 메시지. 정상이면 null */
    public static String validate(String guess) {
        if (guess == null || guess.length() != 3) {
            return "3자리 숫자를 입력해주세요.";
        }
        if (!guess.matches("\\d{3}")) {
            return "숫자만 입력해주세요.";
        }
        if (guess.charAt(0) == guess.charAt(1) || guess.charAt(0) == guess.charAt(2) || guess.charAt(1) == guess.charAt(2)) {
            return "서로 다른 숫자를 입력해주세요.";
        }
        return null;
    }

    /** 시도 횟수별 지급 포인트 (기존 화면 규칙과 동일) */
    public static int pointFor(int attempts) {
        if (attempts <= 3) return 1000;
        if (attempts <= 5) return 500;
        return 100;
    }

    /**
     * 추측 1회를 판정한다. 이미 맞힌 게임이면 IllegalStateException.
     * 호출 전에 validate 로 입력을 확인해야 한다.
     * 같은 세션의 동시 요청으로 정답 처리(포인트 지급)가 두 번 일어나지 않도록 동기화한다.
     */
    public synchronized Result guess(String guess) {
        if (solved) {
            throw new IllegalStateException("이미 종료된 게임입니다.");
        }
        attempts++;
        int strikes = 0;
        int balls = 0;
        for (int i = 0; i < 3; i++) {
            char c = guess.charAt(i);
            if (c == answer.charAt(i)) {
                strikes++;
            } else if (answer.indexOf(c) >= 0) {
                balls++;
            }
        }
        if (strikes == 3) {
            solved = true;
        }
        return new Result(strikes, balls, attempts, solved);
    }

    public String getAnswer() {
        return answer;
    }

    public int getAttempts() {
        return attempts;
    }

    public boolean isSolved() {
        return solved;
    }

    public static class Result {
        private final int strikes;
        private final int balls;
        private final int attempts;
        private final boolean solved;

        Result(int strikes, int balls, int attempts, boolean solved) {
            this.strikes = strikes;
            this.balls = balls;
            this.attempts = attempts;
            this.solved = solved;
        }

        public int getStrikes() { return strikes; }
        public int getBalls() { return balls; }
        public int getAttempts() { return attempts; }
        public boolean isSolved() { return solved; }
    }
}
