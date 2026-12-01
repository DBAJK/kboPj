package com.pj.kboPj.service;

import org.junit.Test;

import static org.junit.Assert.*;

public class BaseballGameTest {

    @Test
    public void 새_게임의_정답은_서로_다른_3자리_숫자다() {
        for (int i = 0; i < 1000; i++) {
            assertNull(BaseballGame.validate(BaseballGame.newGame().getAnswer()));
        }
    }

    @Test
    public void 입력_검증() {
        assertNotNull(BaseballGame.validate("12"));
        assertNotNull(BaseballGame.validate("12a"));
        assertNotNull(BaseballGame.validate("112"));
        assertNotNull(BaseballGame.validate(null));
        assertNull(BaseballGame.validate("012"));
    }

    @Test
    public void 스트라이크_볼_판정() {
        BaseballGame game = new BaseballGame("123");

        BaseballGame.Result r = game.guess("321");
        assertEquals(1, r.getStrikes());
        assertEquals(2, r.getBalls());

        r = game.guess("456");
        assertEquals(0, r.getStrikes());
        assertEquals(0, r.getBalls());
        assertEquals(2, r.getAttempts());
        assertFalse(r.isSolved());
    }

    @Test
    public void 정답을_맞히면_종료되고_이후_추측은_거부된다() {
        BaseballGame game = new BaseballGame("123");
        BaseballGame.Result r = game.guess("123");
        assertTrue(r.isSolved());
        assertEquals(1, r.getAttempts());

        try {
            game.guess("123");
            fail("종료된 게임에 추측이 허용되면 포인트가 중복 지급된다");
        } catch (IllegalStateException expected) {
            // 정상
        }
    }

    @Test
    public void 시도_횟수별_포인트() {
        assertEquals(1000, BaseballGame.pointFor(1));
        assertEquals(1000, BaseballGame.pointFor(3));
        assertEquals(500, BaseballGame.pointFor(4));
        assertEquals(500, BaseballGame.pointFor(5));
        assertEquals(100, BaseballGame.pointFor(6));
    }
}
