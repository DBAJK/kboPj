package com.pj.kboPj.controller;

import com.pj.kboPj.service.BaseballGame;
import com.pj.kboPj.service.KboPjService;
import com.pj.kboPj.vo.KboPjVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class KboPjController {
    private static final String BASEBALL_GAME_KEY = "baseballGame";

    @Autowired(required = false)
    KboPjService kboPjService;

    @GetMapping("/")
    public String index(@RequestParam(value = "formType", required = false) String formType, Model model) {
        if (formType == null) {
            formType = "mainForm"; // 기본값
        }
        model.addAttribute("formType", formType);
        return "indexForm"; // => indexForm.jsp 출력
    }
    // 별도 URL을 통한 접근도 허용하려면 redirect 사용 가능
    @GetMapping("/loginForm")
    public String loginRedirect() {
        return "redirect:/?formType=login";
    }

    @GetMapping("/joinForm")
    public String joinRedirect() {
        return "redirect:/?formType=join";
    }
    @GetMapping("/myPage")
    public String myPageRedirect() {
        return "redirect:/?formType=myPage";
    }

    @GetMapping("/mainForm")
    public String mainFormRedirect() {
        return "redirect:/?formType=mainForm";
    }
    @GetMapping("/baseballGame")
    public String baseballGameRedirect() {
        return "redirect:/?formType=baseballGame";
    }
    @GetMapping("/scoreBoard")
    public String scoreBoardRedirect() {
        return "redirect:/?formType=scoreBoard";
    }


    @GetMapping("/fanBulletinBoard")
    public String fanBulletinBoardRedirect() {
        return "redirect:/?formType=fanBulletinBoard";
    }

    // 회원가입
    @RequestMapping("/saveJoinForm")
    @ResponseBody
    public void saveJoinForm(KboPjVO vo){
        try {
            kboPjService.saveJoinForm(vo);
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    // 회원가입 아이디 체크
    @RequestMapping("/idCheck")
    @ResponseBody
    public String idCheck(@RequestParam("userId") String userId){
        int cntChk=0;
        String cnt="0";
        try {
            cntChk = kboPjService.idCheck(userId);
            if(cntChk == 1){
                cnt = "1";
            }
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return cnt;
    }

    // 로그인 하기
    @RequestMapping(value = "/service/loginForm", produces = "text/plain; charset=UTF-8")
    @ResponseBody
    public String loginCheck(HttpServletRequest request, KboPjVO vo) {
        String userName = "";
        vo.setUserId(request.getParameter("userId"));
        KboPjVO userChk = kboPjService.login(vo.getUserId(), request.getParameter("userPwd"));

        if(userChk != null){
            HttpSession session = request.getSession();
            userName = userChk.getUserName();
            session.setAttribute("userId", vo.getUserId());
            session.setAttribute("userName", userName);
            session.setAttribute("userSeq", userChk.getUserSeq());
            session.setAttribute("userPoint", userChk.getUserPoint());
            session.setAttribute("userTeamLogo", userChk.getTeamLogo());
            session.setAttribute("userTeamName", userChk.getTeamName());
            session.setAttribute("userTeamId", userChk.getTeamId());
            try {
                int userSeq = userChk.getUserSeq();

                List<KboPjVO> predictions = kboPjService.getUnjudgedPredictions(userSeq);

                int totalRewardPoint = 0;

                for (KboPjVO prediction : predictions) {
                    int gameId = prediction.getGame_id();
                    int predictedTeamId = prediction.getTeamId();
                    prediction.getPrediction_id();

                    Integer winnerTeamId = kboPjService.findWinnerTeamIdByGameId(gameId); // 실제 승리 팀

                    if (winnerTeamId != null) {
                        if (predictedTeamId == winnerTeamId) {
                            // 예측 성공
                            totalRewardPoint += 500;
                            prediction.setIs_correct("win");
                        } else {
                            prediction.setIs_correct("lose");
                        }
                    }else{
                        prediction.setIs_correct("lose");
                    }
                    kboPjService.updatePredictionResult(prediction);
                }

                if (totalRewardPoint > 0) {
                    // 포인트 누적 (증분) 후 세션 갱신
                    int currentPoint = kboPjService.addPoint(vo.getUserId(), totalRewardPoint);
                    session.setAttribute("userPoint", currentPoint);
                }
            } catch (Exception e) {
                e.printStackTrace(); // 실 서비스에서는 로깅 처리
            }

            return userName; // 로그인 성공
        }
        return "";
    }


    //로그아웃
    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false); // 존재하는 세션만 가져옴
        if (session != null) {
            session.invalidate(); // 세션 무효화
        }
        return "redirect:/mainForm"; // 로그아웃 후 메인으로 이동
    }

    // 내 정보 조회
    @GetMapping("/myPageInfo")
    @ResponseBody
    public Map<String, Object> myPageInfo(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Map<String, Object> map = new HashMap<>();
        if (session != null && session.getAttribute("userId") != null){
            String userId = (String) session.getAttribute("userId");
            KboPjVO user = kboPjService.findUserById(userId);  // DAO 통해 정보 조회
            map.put("status", "success");
            map.put("userId", user.getUserId());
            map.put("userName", user.getUserName());
            map.put("phone", user.getUserPhoneNumber());
            map.put("point", user.getUserPoint());
            map.put("birthday", user.getUserBirty());
            map.put("email", user.getEmail());
            map.put("myTeam", user.getTeamName());
            map.put("myTeamLogo", user.getTeamLogo());
        } else {
            map.put("status", "fail");
            map.put("message", "로그인 정보가 없습니다.");
        }
        return map;
    }

    // 정보 수정
    @RequestMapping("/updateUsersInfo")
    @ResponseBody
    public String updateUsersInfo(HttpServletRequest request, KboPjVO vo){
        HttpSession session = request.getSession(false);
        // 수정 대상은 요청 파라미터가 아니라 로그인한 본인(세션)으로 정한다
        String userId = session == null ? null : (String) session.getAttribute("userId");
        if (userId == null) {
            return "fail";
        }
        try {
            vo.setUserId(userId);
            vo.setUserPwd(request.getParameter("userPwd"));
            vo.setUserName(request.getParameter("userName"));
            kboPjService.updateUser(vo);
            String userName = request.getParameter("userName");
            if (userName != null && !userName.isEmpty()) {
                session.setAttribute("userName", userName);
            }
            return "success";
        } catch (Exception e) {
            e.printStackTrace();
            return "fail";
        }
    }
    // 숫자야구 : 새 게임. 정답은 세션에만 둔다
    @PostMapping("/service/game/start")
    @ResponseBody
    public Map<String, Object> startGame(HttpSession session) {
        session.setAttribute(BASEBALL_GAME_KEY, BaseballGame.newGame());
        Map<String, Object> result = new HashMap<>();
        result.put("status", "ok");
        return result;
    }

    // 숫자야구 : 추측 1회 판정. 정답이면 서버가 시도 횟수로 포인트를 계산해 지급한다
    @PostMapping("/service/game/guess")
    @ResponseBody
    public Map<String, Object> guess(HttpSession session, @RequestParam("guess") String guess) {
        Map<String, Object> result = new HashMap<>();
        BaseballGame game = (BaseballGame) session.getAttribute(BASEBALL_GAME_KEY);
        if (game == null || game.isSolved()) {
            result.put("status", "noGame");
            result.put("message", "새 게임을 시작해주세요.");
            return result;
        }
        String error = BaseballGame.validate(guess);
        if (error != null) {
            result.put("status", "invalid");
            result.put("message", error);
            return result;
        }

        BaseballGame.Result judged;
        try {
            judged = game.guess(guess);
        } catch (IllegalStateException e) {
            result.put("status", "noGame");
            result.put("message", "새 게임을 시작해주세요.");
            return result;
        }
        result.put("status", "ok");
        result.put("strikes", judged.getStrikes());
        result.put("balls", judged.getBalls());
        result.put("attempts", judged.getAttempts());
        result.put("solved", judged.isSolved());

        if (judged.isSolved()) {
            result.put("answer", game.getAnswer());
            String userId = (String) session.getAttribute("userId");
            if (userId != null) {
                int point = BaseballGame.pointFor(judged.getAttempts());
                int totalPoint = kboPjService.addPoint(userId, point);
                session.setAttribute("userPoint", totalPoint);
                result.put("point", point);
                result.put("totalPoint", totalPoint);
            }
        }
        return result;
    }

    @GetMapping("/service/fanBulletinBoard")
    public String getFanBoardListData(HttpServletRequest request, KboPjVO vo, Model model,
                                      @RequestParam(required = false) String keyword) {

        KboPjVO param = new KboPjVO();
        int teamId = 0; // 기본값 설정

        // 세션 안전하게 가져오기
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object teamIdObj = session.getAttribute("userTeamId");

            // 1. null 체크 + 타입 검증
            if (teamIdObj instanceof Integer) {
                teamId = (Integer) teamIdObj;
            }
            // 2. 숫자형 문자열 대응 (선택적)
            else if (teamIdObj instanceof String) {
                try {
                    teamId = Integer.parseInt((String) teamIdObj);
                } catch (NumberFormatException e) {
                    // 로깅 처리
                }
            }
        }

        param.setTeamId(teamId);
        param.setKeyword(keyword);

        List<KboPjVO> boardList = kboPjService.getBoardList(param);
        int totalCount = kboPjService.getBoardCount(param);

        model.addAttribute("boardList", boardList);
        model.addAttribute("totalCount", totalCount);
        model.addAttribute("keyword", keyword);

        return "fanBulletinBoard";
    }

    @PostMapping("/service/insertBoard")
    @ResponseBody
    public String insertFanBoard(HttpSession session, KboPjVO vo) {
        try {
            int teamId = (int) session.getAttribute("userTeamId");
            int userSeq = (int) session.getAttribute("userSeq");

            vo.setTeamId(teamId);
            vo.setUserSeq(userSeq);

            kboPjService.insertFanBoard(vo);
            return "success";
        } catch (Exception e) {
            e.printStackTrace();
            return "error";
        }
    }

    @PostMapping("/service/updateBoard")
    @ResponseBody
    public String updateFanBoard(HttpSession session, KboPjVO vo) {
        try {
            int teamId = (int) session.getAttribute("userTeamId");
            int userSeq = (int) session.getAttribute("userSeq");
            vo.setTeamId(teamId);
            vo.setUserSeq(userSeq);

            // 작성자 · 팀이 일치하는 글만 수정된다
            return kboPjService.updateFanBoard(vo) == 1 ? "success" : "fail";
        } catch (Exception e) {
            e.printStackTrace();
            return "error";
        }
    }

    @RequestMapping(value = "/service/deleteBoard", method = RequestMethod.POST)
    @ResponseBody
    public String delFanBoard(HttpSession session, KboPjVO vo,
                              @RequestParam("boardId") int boardId) {
        Integer teamId = (Integer) session.getAttribute("userTeamId");
        Integer userSeq = (Integer) session.getAttribute("userSeq");
        if (teamId == null || userSeq == null) {
            return "fail";
        }
        vo.setBoardId(boardId);
        vo.setTeamId(teamId);
        vo.setUserSeq(userSeq);

        // 작성자 · 팀이 일치하는 글만 삭제된다
        return kboPjService.delFanBoard(vo) == 1 ? "success" : "fail";
    }


    @GetMapping("/service/scoreBoard")
    public String getScoreBoard(HttpSession session, @RequestParam(required = false) String date, KboPjVO vo, Model model) {
        Integer userSeq = (Integer) session.getAttribute("userSeq");
        if (userSeq != null) {
            vo.setUserSeq(userSeq); // 세션 값이 있을 때만 설정
        } else {
            vo.setUserSeq(0);
        }

        vo.setGameDate(date);
        List<KboPjVO> games = kboPjService.getGamesByDate(vo);
        model.addAttribute("games", games);
        model.addAttribute("date", date);
        model.addAttribute("formType", "scoreBoard");
        return "scoreBoard";
    }

    @GetMapping("/service/playerStats")
    public String getPlayerStats(@RequestParam(required = false) String recordType, Model model) {
        List<KboPjVO> playerList = kboPjService.selectPlayerStats(recordType);
        model.addAttribute("playerList", playerList);
        model.addAttribute("recordType", recordType);
        model.addAttribute("formType", "mainForm");
        return "mainForm";
    }

    @RequestMapping("/service/updatePrediction")
    @ResponseBody
    public void predictionMatchInsert(HttpSession session,
                                      KboPjVO vo,
                                      @RequestParam("game_id") int gameId,
                                      @RequestParam("teamID") int teamId) {
        try {
            Integer userTeamId = (Integer) session.getAttribute("userTeamId");
            Integer userSeq = (Integer) session.getAttribute("userSeq");
            vo.setUserSeq(userSeq);
            vo.setTeamId(userTeamId);
            vo.setGame_id(gameId);
            vo.setTeamId(teamId);

            kboPjService.predictionMatchInsert(vo);
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

}