package com.campus.market.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.market.entity.OperationLog;
import com.campus.market.entity.User;
import com.campus.market.mapper.OperationLogMapper;
import com.campus.market.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志服务
 * 审核、封禁、拉黑等关键操作统一写日志，管理员后台可查
 */
@Service
public class OperationLogService {

    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private UserMapper userMapper;

    public void record(Long operatorId, String action, String detail) {
        OperationLog log = new OperationLog();
        log.setOperatorId(operatorId);
        User operator = operatorId == null ? null : userMapper.selectById(operatorId);
        log.setOperatorName(operator == null ? "系统" : operator.getUsername());
        log.setAction(action);
        log.setDetail(detail);
        log.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(log);
    }

    /** 最近 200 条操作日志 */
    public List<OperationLog> latest() {
        return operationLogMapper.selectList(new QueryWrapper<OperationLog>()
                .orderByDesc("create_time").last("limit 200"));
    }
}
