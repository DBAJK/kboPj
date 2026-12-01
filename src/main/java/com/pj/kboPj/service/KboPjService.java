package com.pj.kboPj.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pj.kboPj.dao.KboPjDAO;
import com.pj.kboPj.vo.KboPjVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class KboPjService {
    private final ObjectMapper objectMapper = new ObjectMapper(); // ObjectMapper 인스턴스 생성
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired(required = false)
    private KboPjDAO kboPjDAO;


    public void saveJoinForm(KboPjVO vo) throws Exception{
        vo.setUserPwd(passwordEncoder.encode(vo.getUserPwd()));
        kboPjDAO.saveJoinForm(vo);
    }

    public int idCheck(String userId) throws Exception{
        return kboPjDAO.idCheck(userId);
    }

    /**
     * 로그인. 아이디로 조회한 뒤 BCrypt 로 비밀번호를 확인한다. 실패하면 null.
     * 리팩토링 이전에 가입한 평문 비밀번호 계정은 로그인에 성공하는 순간 해시로 바꿔 저장한다.
     */
    public KboPjVO login(String userId, String rawPassword) {
        if (userId == null || rawPassword == null || rawPassword.isEmpty()) {
            return null;
        }
        KboPjVO user = kboPjDAO.findLoginUser(userId);
        if (user == null || user.getUserPwd() == null) {
            return null;
        }

        String stored = user.getUserPwd();
        boolean matched;
        if (isBcryptHash(stored)) {
            matched = passwordEncoder.matches(rawPassword, stored);
        } else {
            matched = stored.equals(rawPassword);
            if (matched) {
                kboPjDAO.updatePassword(userId, passwordEncoder.encode(rawPassword));
            }
        }
        user.setUserPwd(null); // 비밀번호는 서비스 밖으로 내보내지 않는다
        return matched ? user : null;
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    public KboPjVO findUserById(String userId){
        return kboPjDAO.findUserById(userId);
    }

    public void updateUser(KboPjVO vo) throws Exception{
        if (vo.getUserPwd() != null && !vo.getUserPwd().isEmpty()) {
            vo.setUserPwd(passwordEncoder.encode(vo.getUserPwd()));
        }
        kboPjDAO.updateUser(vo);
    }

    /** 포인트 증분 지급. 갱신 후 현재 포인트를 반환한다 */
    public int addPoint(String userId, int point) {
        kboPjDAO.addPoint(userId, point);
        return kboPjDAO.findUserById(userId).getUserPoint();
    }

    public List<KboPjVO> selectPlayerStats(String recordType){
        return kboPjDAO.selectPlayerStats(recordType);
    }

    public List<KboPjVO> getBoardList(KboPjVO vo){
        return kboPjDAO.selectAllBoards(vo);
    }
    public int getBoardCount(KboPjVO vo){
        return kboPjDAO.countBoards(vo);
    }
    /** 본인 글만 삭제된다. 삭제된 건수 반환 (0 이면 권한 없음 또는 없는 글) */
    public int delFanBoard(KboPjVO vo){
        return kboPjDAO.delFanBoard(vo);
    }
    public void insertFanBoard(KboPjVO vo){
        kboPjDAO.insertFanBoard(vo);
    }
    /** 본인 글만 수정된다. 수정된 건수 반환 (0 이면 권한 없음 또는 없는 글) */
    public int updateFanBoard(KboPjVO vo){
        return kboPjDAO.updateFanBoard(vo);
    }

    public List<KboPjVO> getGamesByDate(KboPjVO vo) {
        List<KboPjVO> games = kboPjDAO.selectGamesByDate(vo);

        for (KboPjVO game : games) {
            // home_innings 파싱
            Map<String, Integer> homeInnings = parseJsonToMap(game.getHome_innings());
            game.setTeam1Scores(convertInningsToList(homeInnings));

            // away_innings 파싱
            Map<String, Integer> awayInnings = parseJsonToMap(game.getAway_innings());
            game.setTeam2Scores(convertInningsToList(awayInnings));

            Map<String, Integer> parsedTeam1Total = parseJsonToMap(game.getHome_total());
            game.setTeam1Total(convertStatMapToList(parsedTeam1Total));

            Map<String, Integer> parsedTeam2Total = parseJsonToMap(game.getAway_total());
            game.setTeam2Total(convertStatMapToList(parsedTeam2Total));

        }
        return games;
    }

    private List<Integer> convertInningsToList(Map<String, Integer> innings) {
        List<Integer> scores = new ArrayList<>();
        for (int i=1; i<=12; i++) {
            scores.add(innings.getOrDefault(String.valueOf(i), 0));
        }
        return scores;
    }
    public List<Integer> convertStatMapToList(Map<String, Integer> statMap) {
        return Arrays.asList(
            statMap.getOrDefault("R", 0),
            statMap.getOrDefault("H", 0),
            statMap.getOrDefault("E", 0),
            statMap.getOrDefault("B", 0)
        );
    }

    private Map<String, Integer> parseJsonToMap(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Integer>>() {});
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            return Collections.emptyMap();
        }
    }
    public int  predictionMatchInsert(KboPjVO vo) {
        return kboPjDAO.insertPredictionMatch(vo);
    }
    public List<KboPjVO> getUnjudgedPredictions(int userSeq){
        return kboPjDAO.getUnjudgedPredictions(userSeq);
    }
    public Integer findWinnerTeamIdByGameId(int gameId){
        return kboPjDAO.findWinnerTeamIdByGameId(gameId);
    }
    public void updatePredictionResult(KboPjVO prediction){
        kboPjDAO.updatePredictionResult(prediction);
    }

}
