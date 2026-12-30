package com.gameteam.service;

import com.gameteam.common.BusinessException;
import com.gameteam.dao.MemberDao;
import com.gameteam.dao.RegistrationDao;
import com.gameteam.dao.TeamDao;
import com.gameteam.dao.TournamentDao;
import com.gameteam.entity.Registration;
import com.gameteam.entity.Team;
import com.gameteam.entity.Tournament;
import com.gameteam.vo.RegistrationVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 报名业务逻辑（JDBC 实现，无 Spring）。
 * 业务校验统一封装为 requireXxx 校验方法：违规抛出携带中文提示的 BusinessException。
 */
public class RegistrationService {

    private final RegistrationDao registrationDao;
    private final TournamentDao tournamentDao;
    private final TeamDao teamDao;
    private final MemberDao memberDao;

    public RegistrationService() {
        this(new RegistrationDao(), new TournamentDao(), new TeamDao(), new MemberDao());
    }

    /** 供单元测试注入桩 DAO（同包可见）。 */
    RegistrationService(RegistrationDao registrationDao, TournamentDao tournamentDao,
                        TeamDao teamDao, MemberDao memberDao) {
        this.registrationDao = registrationDao;
        this.tournamentDao = tournamentDao;
        this.teamDao = teamDao;
        this.memberDao = memberDao;
    }

    /** 报名列表，附带赛事与战队信息。 */
    public List<RegistrationVO> list() {
        return registrationDao.listVO();
    }

    /**
     * 战队报名参加赛事。按顺序执行以下校验（对应需求文档 R1–R7）：
     * R1 赛事存在 → R2 赛事处于「报名中」状态 → R3 未过报名截止时间 →
     * R4 战队存在 → R5 队员人数满足要求 → R6 未达报名战队上限 → R7 未重复报名。
     */
    public Registration register(Long tournamentId, Long teamId) {
        Tournament tournament = requireTournament(tournamentId);
        requireRegistrationOpen(tournament);
        requireBeforeDeadline(tournament);
        requireTeam(teamId);
        requireEnoughMembers(tournament, teamId);
        requireCapacity(tournament, tournamentId);
        requireNotDuplicated(tournamentId, teamId);

        Registration registration = new Registration();
        registration.setTournamentId(tournamentId);
        registration.setTeamId(teamId);
        registration.setStatus(0);
        registration.setRegisterTime(LocalDateTime.now());
        registrationDao.insert(registration);
        return registration;
    }

    /** 审核报名：通过(1) / 拒绝(2)。 */
    public Registration review(Long id, Integer status) {
        if (status == null || (status != 1 && status != 2)) {
            throw new BusinessException("审核状态只能为 1(通过) 或 2(拒绝)");
        }
        Registration registration = requireRegistration(id);
        registrationDao.updateStatus(id, status);
        registration.setStatus(status);
        return registration;
    }

    public void delete(Long id) {
        requireRegistration(id);
        registrationDao.deleteById(id);
    }

    // ---------- 统一校验方法（违规抛出 BusinessException，携带中文提示） ----------

    /** R1：赛事必须存在。 */
    private Tournament requireTournament(Long tournamentId) {
        Tournament tournament = tournamentDao.getById(tournamentId);
        if (tournament == null) {
            throw new BusinessException("赛事不存在");
        }
        return tournament;
    }

    /** R2：赛事必须处于「报名中」状态（status = 1）。 */
    private void requireRegistrationOpen(Tournament tournament) {
        if (tournament.getStatus() == null || tournament.getStatus() != 1) {
            throw new BusinessException("该赛事当前不在报名阶段");
        }
    }

    /** R3：未过报名截止时间（未设置截止时间视为不限制）。 */
    private void requireBeforeDeadline(Tournament tournament) {
        if (tournament.getRegistrationDeadline() != null
                && LocalDateTime.now().isAfter(tournament.getRegistrationDeadline())) {
            throw new BusinessException("报名已截止");
        }
    }

    /** R4：战队必须存在。 */
    private Team requireTeam(Long teamId) {
        Team team = teamDao.getById(teamId);
        if (team == null) {
            throw new BusinessException("战队不存在");
        }
        return team;
    }

    /** R5：战队队员人数 >= 赛事每队人数要求。 */
    private void requireEnoughMembers(Tournament tournament, Long teamId) {
        int memberCount = memberDao.countByTeam(teamId);
        if (tournament.getTeamSize() != null && memberCount < tournament.getTeamSize()) {
            throw new BusinessException("队员人数不足，该赛事要求每队至少 "
                    + tournament.getTeamSize() + " 人，当前 " + memberCount + " 人");
        }
    }

    /** R6：已报名（未拒绝）战队数量 < 报名战队数量上限。 */
    private void requireCapacity(Tournament tournament, Long tournamentId) {
        long registered = registrationDao.countActive(tournamentId);
        if (tournament.getMaxTeams() != null && registered >= tournament.getMaxTeams()) {
            throw new BusinessException("报名战队数量已达上限");
        }
    }

    /** R7：同一战队不能重复报名同一赛事。 */
    private void requireNotDuplicated(Long tournamentId, Long teamId) {
        if (registrationDao.exists(tournamentId, teamId)) {
            throw new BusinessException("该战队已报名此赛事，请勿重复报名");
        }
    }

    /** 报名记录必须存在（审核 / 删除共用）。 */
    private Registration requireRegistration(Long id) {
        Registration registration = registrationDao.getById(id);
        if (registration == null) {
            throw new BusinessException("报名记录不存在");
        }
        return registration;
    }
}
