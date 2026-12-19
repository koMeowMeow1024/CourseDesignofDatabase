package com.scms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scms.common.BizException;
import com.scms.dto.LoginRequest;
import com.scms.dto.LoginResponse;
import com.scms.dto.UserInfoResponse;
import com.scms.entity.Student;
import com.scms.entity.Teacher;
import com.scms.entity.UserAccount;
import com.scms.mapper.StudentMapper;
import com.scms.mapper.TeacherMapper;
import com.scms.mapper.UserAccountMapper;
import com.scms.security.JwtUtil;
import com.scms.security.LoginUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private final UserAccountMapper userAccountMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // 简单内存登录失败计数：key=username, value=[failCount, lockUntilEpochMs]
    private final Map<String, long[]> loginAttempts = new ConcurrentHashMap<>();
    private static final int MAX_FAILS = 5;
    private static final long LOCK_MS = 10 * 60 * 1000L;

    public AuthService(UserAccountMapper userAccountMapper, StudentMapper studentMapper,
                       TeacherMapper teacherMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userAccountMapper = userAccountMapper;
        this.studentMapper = studentMapper;
        this.teacherMapper = teacherMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponse login(LoginRequest req) {
        String username = req.getUsername().trim();
        checkLocked(username);

        UserAccount account = userAccountMapper.selectOne(
                new LambdaQueryWrapper<UserAccount>().eq(UserAccount::getUsername, username));
        if (account == null) {
            onFail(username);
            throw BizException.of(401, "用户名或密码错误");
        }
        if (!"启用".equals(account.getStatus())) {
            throw BizException.of(403, "账号已禁用");
        }
        if (!passwordEncoder.matches(req.getPassword(), account.getPasswordHash())) {
            onFail(username);
            throw BizException.of(401, "用户名或密码错误");
        }
        // 登录成功：清除失败计数
        loginAttempts.remove(username);
        account.setLastLogin(LocalDateTime.now());
        userAccountMapper.updateById(account);

        String name = resolveName(account);
        LoginUser user = new LoginUser(account.getUserId(), account.getUsername(), account.getRole(), account.getRefId(), name);
        String token = jwtUtil.generateToken(user);
        // userId 返回业务主键（学生 student_id / 教师 teacher_id），前端会把它当 studentId/teacherId 用
        Integer bizId = account.getRefId() != null ? account.getRefId() : account.getUserId();
        return new LoginResponse(token, account.getRole(), bizId, name);
    }

    public UserInfoResponse me(LoginUser current) {
        // 刷新展示名（防止姓名变更后 token 里旧）
        UserAccount account = userAccountMapper.selectById(current.getUserId());
        if (account == null || !"启用".equals(account.getStatus())) {
            throw BizException.of(401, "未登录或token失效");
        }
        String name = resolveName(account);
        return new UserInfoResponse(account.getUserId(), account.getUsername(), account.getRole(), name, account.getRefId());
    }

    public String resolveName(UserAccount account) {
        if ("STUDENT".equals(account.getRole()) && account.getRefId() != null) {
            Student s = studentMapper.selectById(account.getRefId());
            return s != null ? s.getName() : account.getUsername();
        }
        if ("TEACHER".equals(account.getRole()) && account.getRefId() != null) {
            Teacher t = teacherMapper.selectById(account.getRefId());
            return t != null ? t.getName() : account.getUsername();
        }
        return "管理员";
    }

    private void checkLocked(String username) {
        long[] v = loginAttempts.get(username);
        if (v == null) return;
        long lockUntil = v[1];
        if (lockUntil > System.currentTimeMillis()) {
            long minutes = Math.max(1, (lockUntil - System.currentTimeMillis()) / 60000);
            throw BizException.of(401, "登录失败次数过多，请" + minutes + "分钟后再试");
        }
        if (lockUntil > 0) {
            loginAttempts.remove(username);
        }
    }

    private void onFail(String username) {
        loginAttempts.compute(username, (k, v) -> {
            if (v == null || (v[1] > 0 && v[1] <= System.currentTimeMillis())) {
                v = new long[]{0, 0};
            }
            v[0] = v[0] + 1;
            if (v[0] >= MAX_FAILS) {
                v[1] = System.currentTimeMillis() + LOCK_MS;
            }
            return v;
        });
    }
}
