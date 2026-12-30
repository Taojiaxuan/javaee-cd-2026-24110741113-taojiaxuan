package com.gameteam.service;

import com.gameteam.common.BusinessException;
import com.gameteam.dao.MemberDao;
import com.gameteam.dao.RegistrationDao;
import com.gameteam.dao.TeamDao;
import com.gameteam.dao.TournamentDao;
import com.gameteam.entity.Registration;
import com.gameteam.entity.Team;
import com.gameteam.entity.Tournament;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 报名业务规则（R1–R7）边界单元测试。
 * 使用桩 DAO（继承 DAO 覆写查询方法），不依赖数据库，`mvn test` 即可运行；
 * 用例与 docs/演示脚本与测试用例.md 第 3 节的 TC 清单一一对应。
 */
class RegistrationServiceTest {

    private static final Long TOURNAMENT_ID = 1L;
    private static final Long TEAM_ID = 10L;

    private StubTournamentDao tournamentDao;
    private StubTeamDao teamDao;
    private StubMemberDao memberDao;
    private StubRegistrationDao registrationDao;
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        tournamentDao = new StubTournamentDao();
        teamDao = new StubTeamDao();
        memberDao = new StubMemberDao();
        registrationDao = new StubRegistrationDao();
        service = new RegistrationService(registrationDao, tournamentDao, teamDao, memberDao);
    }

    // ---------- R1 赛事必须存在 ----------

    @Test
    @DisplayName("R1：赛事不存在 → 赛事不存在")
    void r1_tournamentNotFound() {
        tournamentDao.tournament = null;
        assertRegisterError("赛事不存在");
    }

    // ---------- R2 赛事必须处于「报名中」状态 ----------

    @ParameterizedTest(name = "status = {0}")
    @NullSource
    @ValueSource(ints = {0, 2, 3})
    @DisplayName("R2：赛事状态不是「报名中」(null / 0 / 2 / 3) → 该赛事当前不在报名阶段")
    void r2_notInRegistrationStage(Integer status) {
        tournamentDao.tournament.setStatus(status);
        assertRegisterError("该赛事当前不在报名阶段");
    }

    // ---------- R3 未过报名截止时间 ----------

    @Test
    @DisplayName("R3：已过报名截止时间 → 报名已截止")
    void r3_deadlinePassed() {
        tournamentDao.tournament.setRegistrationDeadline(LocalDateTime.now().minusMinutes(1));
        assertRegisterError("报名已截止");
    }

    @Test
    @DisplayName("R3 边界：截止时间在将来 → 校验通过，报名成功")
    void r3_deadlineInFuture_passes() {
        tournamentDao.tournament.setRegistrationDeadline(LocalDateTime.now().plusMinutes(10));
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertNotNull(r);
    }

    @Test
    @DisplayName("R3 边界：未设置截止时间(null) → 不限制，报名成功")
    void r3_deadlineNull_passes() {
        tournamentDao.tournament.setRegistrationDeadline(null);
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertNotNull(r);
    }

    // ---------- R4 战队必须存在 ----------

    @Test
    @DisplayName("R4：战队不存在 → 战队不存在")
    void r4_teamNotFound() {
        teamDao.team = null;
        assertRegisterError("战队不存在");
    }

    // ---------- R5 队员人数 ≥ 赛事每队人数要求 ----------

    @Test
    @DisplayName("R5：队员人数不足 → 队员人数不足，该赛事要求每队至少 5 人，当前 4 人")
    void r5_notEnoughMembers() {
        memberDao.count = 4; // teamSize = 5，差 1 人
        assertRegisterError("队员人数不足，该赛事要求每队至少 5 人，当前 4 人");
    }

    @Test
    @DisplayName("R5 边界：队员人数刚好等于要求(5 == 5) → 校验通过，报名成功")
    void r5_membersExactlyEqual_passes() {
        memberDao.count = 5;
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertEquals(0, r.getStatus().intValue());
    }

    @Test
    @DisplayName("R5 边界：队内 0 人 → 提示当前 0 人")
    void r5_zeroMembers() {
        memberDao.count = 0;
        assertRegisterError("队员人数不足，该赛事要求每队至少 5 人，当前 0 人");
    }

    @Test
    @DisplayName("R5 边界：赛事未设置人数要求(teamSize=null) → 跳过人数校验")
    void r5_teamSizeNull_skipsCheck() {
        tournamentDao.tournament.setTeamSize(null);
        memberDao.count = 0;
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertNotNull(r);
    }

    // ---------- R6 已报名（未拒绝）战队数量 < 报名战队数量上限 ----------

    @Test
    @DisplayName("R6：已报名数等于上限(16 == 16) → 报名战队数量已达上限")
    void r6_capacityReached() {
        registrationDao.activeCount = 16; // maxTeams = 16
        assertRegisterError("报名战队数量已达上限");
    }

    @Test
    @DisplayName("R6 边界：已报名数 = 上限-1(15) → 校验通过，报名成功")
    void r6_oneSlotLeft_passes() {
        registrationDao.activeCount = 15; // maxTeams - 1
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertNotNull(r);
    }

    @Test
    @DisplayName("R6 边界：赛事未设置上限(maxTeams=null) → 跳过上限校验")
    void r6_maxTeamsNull_skipsCheck() {
        tournamentDao.tournament.setMaxTeams(null);
        registrationDao.activeCount = 999;
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertNotNull(r);
    }

    // ---------- R7 同一战队不能重复报名同一赛事 ----------

    @Test
    @DisplayName("R7：同一战队重复报名 → 该战队已报名此赛事，请勿重复报名")
    void r7_duplicateRegistration() {
        registrationDao.exists = true;
        assertRegisterError("该战队已报名此赛事，请勿重复报名");
    }

    // ---------- 报名成功路径 ----------

    @Test
    @DisplayName("报名成功：初始状态待审核(0)、写入报名时间、insert 被调用且回填 ID")
    void register_success() {
        Registration r = service.register(TOURNAMENT_ID, TEAM_ID);
        assertEquals(100L, r.getId().longValue()); // 桩 insert 回填 ID
        assertEquals(TOURNAMENT_ID, r.getTournamentId());
        assertEquals(TEAM_ID, r.getTeamId());
        assertEquals(0, r.getStatus().intValue());
        assertNotNull(r.getRegisterTime());
        assertEquals(1, registrationDao.inserted.size());
        assertSame(r, registrationDao.inserted.get(0));
    }

    // ---------- 校验先后顺序（按 R1→R7 依次触发，先命中的规则先报错） ----------

    @Test
    @DisplayName("顺序：R2（未开放报名）先于 R4（战队不存在）触发")
    void order_r2BeforeR4() {
        tournamentDao.tournament.setStatus(0);
        teamDao.team = null;
        assertRegisterError("该赛事当前不在报名阶段");
    }

    @Test
    @DisplayName("顺序：R3（已截止）先于 R4（战队不存在）触发")
    void order_r3BeforeR4() {
        tournamentDao.tournament.setRegistrationDeadline(LocalDateTime.now().minusDays(1));
        teamDao.team = null;
        assertRegisterError("报名已截止");
    }

    @Test
    @DisplayName("顺序：R6（已达上限）先于 R7（重复报名）触发")
    void order_r6BeforeR7() {
        registrationDao.activeCount = 16;
        registrationDao.exists = true;
        assertRegisterError("报名战队数量已达上限");
    }

    // ---------- 审核 ----------

    @ParameterizedTest(name = "status = {0}")
    @NullSource
    @ValueSource(ints = {0, 3})
    @DisplayName("审核：状态非法(null / 0 / 3) → 审核状态只能为 1(通过) 或 2(拒绝)")
    void review_invalidStatus(Integer status) {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.review(100L, status));
        assertEquals("审核状态只能为 1(通过) 或 2(拒绝)", ex.getMessage());
    }

    @Test
    @DisplayName("审核：报名记录不存在 → 报名记录不存在")
    void review_notFound() {
        registrationDao.registration = null;
        BusinessException ex = assertThrows(BusinessException.class, () -> service.review(100L, 1));
        assertEquals("报名记录不存在", ex.getMessage());
    }

    @Test
    @DisplayName("审核：通过(1) → 状态更新为 1")
    void review_approve() {
        registrationDao.registration = existingRegistration();
        Registration r = service.review(100L, 1);
        assertEquals(1, r.getStatus().intValue());
        assertEquals(100L, registrationDao.updatedId.longValue());
        assertEquals(1, registrationDao.updatedStatus.intValue());
    }

    @Test
    @DisplayName("审核：拒绝(2) → 状态更新为 2")
    void review_reject() {
        registrationDao.registration = existingRegistration();
        Registration r = service.review(100L, 2);
        assertEquals(2, r.getStatus().intValue());
        assertEquals(2, registrationDao.updatedStatus.intValue());
    }

    // ---------- 删除 ----------

    @Test
    @DisplayName("删除：报名记录不存在 → 报名记录不存在")
    void delete_notFound() {
        registrationDao.registration = null;
        BusinessException ex = assertThrows(BusinessException.class, () -> service.delete(100L));
        assertEquals("报名记录不存在", ex.getMessage());
    }

    @Test
    @DisplayName("删除：记录存在 → 调用 deleteById")
    void delete_success() {
        registrationDao.registration = existingRegistration();
        service.delete(100L);
        assertEquals(100L, registrationDao.deletedId.longValue());
    }

    // ---------- 辅助 ----------

    /** 断言 register 抛出指定中文提示的 BusinessException（code=400）。 */
    private BusinessException assertRegisterError(String expectedMessage) {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.register(TOURNAMENT_ID, TEAM_ID));
        assertEquals(expectedMessage, ex.getMessage());
        assertEquals(400, ex.getCode().intValue());
        return ex;
    }

    private Registration existingRegistration() {
        Registration reg = new Registration();
        reg.setId(100L);
        reg.setTournamentId(TOURNAMENT_ID);
        reg.setTeamId(TEAM_ID);
        reg.setStatus(0);
        return reg;
    }

    // ---------- 桩 DAO（覆写查询方法，不访问数据库） ----------

    /** 赛事桩：默认一场「报名中」的赛事（status=1、teamSize=5、maxTeams=16、未设截止时间）。 */
    static class StubTournamentDao extends TournamentDao {
        Tournament tournament;

        StubTournamentDao() {
            tournament = new Tournament();
            tournament.setId(TOURNAMENT_ID);
            tournament.setName("校园联赛");
            tournament.setStatus(1);
            tournament.setTeamSize(5);
            tournament.setMaxTeams(16);
        }

        @Override
        public Tournament getById(Long id) {
            return tournament;
        }
    }

    /** 战队桩：默认存在一支战队。 */
    static class StubTeamDao extends TeamDao {
        Team team;

        StubTeamDao() {
            team = new Team();
            team.setId(TEAM_ID);
            team.setName("峡谷王者");
        }

        @Override
        public Team getById(Long id) {
            return team;
        }
    }

    /** 队员桩：可配置队员数量（默认 5 人）。 */
    static class StubMemberDao extends MemberDao {
        int count = 5;

        @Override
        public int countByTeam(Long teamId) {
            return count;
        }
    }

    /** 报名桩：可配置已报名数量 / 是否重复，并记录 insert / updateStatus / deleteById 的调用。 */
    static class StubRegistrationDao extends RegistrationDao {
        long activeCount = 0;
        boolean exists = false;
        Registration registration; // getById 返回值（审核 / 删除用例）
        final List<Registration> inserted = new ArrayList<>();
        Long updatedId;
        Integer updatedStatus;
        Long deletedId;

        @Override
        public long countActive(Long tournamentId) {
            return activeCount;
        }

        @Override
        public boolean exists(Long tournamentId, Long teamId) {
            return exists;
        }

        @Override
        public void insert(Registration r) {
            r.setId(100L);
            inserted.add(r);
        }

        @Override
        public Registration getById(Long id) {
            return registration;
        }

        @Override
        public void updateStatus(Long id, Integer status) {
            updatedId = id;
            updatedStatus = status;
        }

        @Override
        public void deleteById(Long id) {
            deletedId = id;
        }
    }
}
