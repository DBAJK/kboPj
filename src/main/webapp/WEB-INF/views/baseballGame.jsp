<%--
  Created by IntelliJ IDEA.
  User: jgkim
  Date: 2025-06-12
  Time: 오후 9:19
  To change this template use File | Settings | File Templates.
--%>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions"%>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt"%>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags"%>
<script src="https://code.jquery.com/jquery-3.4.1.js"></script>

<link href="/resources/css/gameBoard.css" rel="stylesheet" type="text/css">
<div class="game-body">
<div class="game-container">
    <h1>숫자 야구</h1>
    <p class="subtitle">3자리 숫자를 맞춰보세요!</p>

    <div class="input-section">
        <input type="text" id="guessInput" class="guessInput" placeholder="123" maxlength="3">
        <button class="guess-btn" onclick="makeGuess()">추측하기</button>
    </div>

    <div class="game-info">
        <div class="info-item">
            <div class="info-label">시도 횟수</div>
            <div class="info-value" id="attempts">0</div>
        </div>
        <div class="info-item">
            <div class="info-label">최고 기록</div>
            <div class="info-value" id="bestScore">-</div>
        </div>
    </div>

    <button class="new-game-btn" onclick="newGame()">새 게임</button>

    <div id="message"></div>
    <div id="errorMessage" class="error-message"></div>

    <div class="history" id="history"></div>

    <div class="rules">
        <h3>게임 규칙</h3>
        <p><strong>스트라이크:</strong> 숫자와 위치가 모두 맞음</p>
        <p><strong>볼:</strong> 숫자는 맞지만 위치가 틀림</p>
        <p><strong>아웃:</strong> 맞는 숫자가 없음</p>
        <p>• 서로 다른 3자리 숫자를 입력하세요</p>
        <p>• 3스트라이크가 되면 성공!</p>
    </div>
</div>
</div>
<script>
    // 정답 · 판정 · 포인트 계산은 서버(/service/game/*)에서 한다. 화면은 입력 검증과 표시만 담당
    let attempts = 0;
    let gameHistory = [];
    let gameOver = false;
    let bestScore = localStorage.getItem('bestScore') || null;

    // 페이지 로드 시 초기화
    document.addEventListener('DOMContentLoaded', function() {
        initGame();
        updateBestScore();

        // 엔터키로 추측하기
        document.getElementById('guessInput').addEventListener('keypress', function(e) {
            if (e.key === 'Enter') {
                makeGuess();
            }
        });
    });

    function validateInput(guess) {
        if (guess.length !== 3) {
            return '3자리 숫자를 입력해주세요.';
        }

        if (!/^\d+$/.test(guess)) {
            return '숫자만 입력해주세요.';
        }

        let digits = guess.split('');
        if (new Set(digits).size !== 3) {
            return '서로 다른 숫자를 입력해주세요.';
        }

        return null;
    }

    function makeGuess() {
        if (gameOver) return;

        const guessInput = document.getElementById('guessInput');
        const guess = guessInput.value.trim();
        const errorElement = document.getElementById('errorMessage');

        // 입력 검증 (서버에서도 다시 검증)
        const error = validateInput(guess);
        if (error) {
            errorElement.textContent = error;
            return;
        }
        errorElement.textContent = '';

        $.ajax({
            type: "POST",
            url: "/service/game/guess",
            data: { guess: guess },
            success: function(res) {
                if (res.status !== 'ok') {
                    errorElement.textContent = res.message || '요청을 처리하지 못했습니다.';
                    return;
                }

                attempts = res.attempts;
                gameHistory.push({
                    guess: guess,
                    strikes: res.strikes,
                    balls: res.balls,
                    attempt: res.attempts
                });
                updateHistory();
                updateAttempts();

                if (res.solved) {
                    gameOver = true;
                    showSuccessMessage(res);
                    updateBestScore();
                    guessInput.disabled = true;
                }
            },
            error: function(xhr, status, error) {
                console.error("판정 요청 실패:", error);
                errorElement.textContent = '판정 요청에 실패했습니다.';
            }
        });

        guessInput.value = '';
        guessInput.focus();
    }

    function showSuccessMessage(res) {
        const messageDiv = document.getElementById('message');
        let html = `
            <div class="success-message">
                축하합니다! ${'${res.attempts}'}번 만에 맞추셨습니다!<br>
                정답: ${'${res.answer}'}<br>`;

        // 로그인 사용자만 서버가 포인트를 지급한다
        if (res.point !== undefined) {
            html += `
                🎁 획득한 포인트: <strong>${'${res.point}'}점</strong><br>
                총 포인트: ${'${res.totalPoint}'}포인트`;
            const pointElement = document.querySelector(".dropdown-menu .user-point");
            if (pointElement) {
                pointElement.innerText = res.totalPoint + ' point';
            }
        }
        messageDiv.innerHTML = html + '</div>';
    }

    function updateHistory() {
        const historyDiv = document.getElementById('history');
        const latest = gameHistory[gameHistory.length - 1];

        let resultText = '';
        if (latest.strikes === 3) {
            resultText = '<span class="strike">3 스트라이크! 🎉</span>';
        } else if (latest.strikes === 0 && latest.balls === 0) {
            resultText = '아웃 ⚾';
        } else {
            let parts = [];
            if (latest.strikes > 0) parts.push(`<span class="strike">${'${latest.strikes}'}S</span>`);
            if (latest.balls > 0) parts.push(`<span class="ball">${'${latest.balls}'}B</span>`);
            resultText = parts.join(' ');
        }

        const historyItem = document.createElement('div');
        historyItem.className = 'history-item';
        historyItem.innerHTML = `
                <span class="guess-number">${'${latest.attempt}'}. ${'${latest.guess}'}</span>
                <span class="result">${'${resultText}'}</span>
            `;

        historyDiv.appendChild(historyItem);
        historyDiv.scrollTop = historyDiv.scrollHeight;
    }

    function updateAttempts() {
        document.getElementById('attempts').textContent = attempts;
    }

    function updateBestScore() {
        const bestScoreElement = document.getElementById('bestScore');
        if (bestScore) {
            bestScoreElement.textContent = bestScore + '번';
        }

        // 게임 완료 시 최고 기록 업데이트
        if (gameHistory.length > 0 && gameHistory[gameHistory.length - 1].strikes === 3) {
            if (!bestScore || attempts < parseInt(bestScore)) {
                bestScore = attempts;
                localStorage.setItem('bestScore', bestScore);
                bestScoreElement.textContent = bestScore + '번';
            }
        }
    }

    function initGame() {
        attempts = 0;
        gameHistory = [];
        gameOver = false;

        const guessInput = document.getElementById('guessInput');
        guessInput.disabled = true; // 서버에 새 게임이 만들어진 뒤 입력 허용
        guessInput.value = '';
        document.getElementById('message').innerHTML = '';
        document.getElementById('errorMessage').textContent = '';
        document.getElementById('history').innerHTML = '';
        updateAttempts();

        $.ajax({
            type: "POST",
            url: "/service/game/start",
            success: function() {
                guessInput.disabled = false;
                guessInput.focus();
            },
            error: function(xhr, status, error) {
                console.error("게임 시작 실패:", error);
                document.getElementById('errorMessage').textContent = '게임을 시작하지 못했습니다. 새로고침 해주세요.';
            }
        });
    }

    function newGame() {
        location.reload();
    }
</script>
