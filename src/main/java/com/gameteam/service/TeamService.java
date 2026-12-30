package com.gameteam.service;

import com.gameteam.common.BusinessException;
import com.gameteam.dao.MemberDao;
import com.gameteam.dao.TeamDao;
import com.gameteam.entity.Team;
import com.gameteam.vo.TeamVO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 战队业务逻辑（JDBC 实现，无 Spring）。
 */
public class TeamService {

    private final TeamDao teamDao = new TeamDao();
    private final MemberDao memberDao = new MemberDao();

    /** 战队列表，附带队员数量。 */
    public List<TeamVO> list() {
        List<TeamVO> result = new ArrayList<>();
        for (Team team : teamDao.listAll()) {
            result.add(toVO(team));
        }
        return result;
    }

    public TeamVO get(Long id) {
        return toVO(requireTeam(id));
    }

    public Team create(Team team) {
        checkNameUnique(team.getName(), null);
        team.setId(null);
        team.setCreateTime(LocalDateTime.now());
        teamDao.insert(team);
        return team;
    }

    public Team update(Team team) {
        requireTeam(team.getId());
        checkNameUnique(team.getName(), team.getId());
        teamDao.update(team);
        return teamDao.getById(team.getId());
    }

    /** 删除战队，同时删除其队员与报名记录。 */
    public void delete(Long id) {
        requireTeam(id);
        teamDao.deleteCascade(id);
    }

    /** 战队必须存在（get / update / delete 共用）。 */
    private Team requireTeam(Long id) {
        Team team = (id == null) ? null : teamDao.getById(id);
        if (team == null) {
            throw new BusinessException("战队不存在");
        }
        return team;
    }

    private void checkNameUnique(String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("战队名称不能为空");
        }
        if (teamDao.existsByName(name, excludeId)) {
            throw new BusinessException("战队名称已存在");
        }
    }

    private TeamVO toVO(Team team) {
        TeamVO vo = new TeamVO();
        vo.setId(team.getId());
        vo.setName(team.getName());
        vo.setTag(team.getTag());
        vo.setCaptainName(team.getCaptainName());
        vo.setContactPhone(team.getContactPhone());
        vo.setDescription(team.getDescription());
        vo.setCreateTime(team.getCreateTime());
        vo.setMemberCount(memberDao.countByTeam(team.getId()));
        return vo;
    }
}
