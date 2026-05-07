package com.rabbiter.association.controller;

import com.rabbiter.association.service.UsersService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.*;

import com.rabbiter.association.entity.Notices;
import com.rabbiter.association.handle.CacheHandle;
import com.rabbiter.association.msg.R;
import com.rabbiter.association.entity.Users;
import com.rabbiter.association.service.NoticesService;
import com.rabbiter.association.utils.IDUtils;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 系统首页控制器
 * 处理登录、退出、个人信息管理等公共请求
 */
@Controller
@RequestMapping("/")
public class IndexController extends BaseController {

    private static final Logger Log = LoggerFactory.getLogger(IndexController.class);

    @Autowired
    private UsersService usersService;

    @Autowired
    private CacheHandle cacheHandle;

    @Autowired
    private NoticesService noticesService;

    /**
     * 获取通知列表（根据用户角色返回不同通知）
     * @param token 用户登录令牌
     * @return 通知列表
     */
    @GetMapping("/sys/notices")
    @ResponseBody
    public R getNoticeList(String token){

        // 根据token获取用户ID，再查询用户信息
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        // 校验用户是否存在
        if(ObjectUtils.isEmpty(user)) {
            return R.error("登录信息不存在，请重新登录");
        }

        // 根据用户类型返回不同通知：0-系统管理员，1-活动管理员，2-普通用户
        if(user.getType() == 0){
            // 系统管理员：获取系统级通知
            List<Notices> list = noticesService.getSysNotices();
            return R.successData(list);
        }else if(user.getType() == 1){
            // 活动管理员：获取所管理活动的通知
            List<Notices> list = noticesService.getManNotices(user.getId());
            return R.successData(list);
        }else{
            // 普通用户：获取所参与活动的通知
            List<Notices> list = noticesService.getMemNotices(user.getId());
            return R.successData(list);
        }
    }

    /**
     * 用户登录验证（核心登录逻辑）
     * @param userName 用户名
     * @param passWord 密码
     * @param session Http会话
     * @return 登录结果，成功时返回token
     */
    @PostMapping("/login")
    @ResponseBody
    public R login(String userName, String passWord, HttpSession session){

        // 记录登录日志
        Log.info("用户登录，用户名：{}， 用户密码：{}", userName, passWord);

        // 步骤1：根据用户名查询用户信息
        Users user = usersService.getUserByUserName(userName);

        // 步骤2：验证用户名是否存在
        if(user == null) {
            return R.error("输入的用户名不存在");
        }else {
            // 步骤3：验证密码是否正确（trim()去除首尾空格）
            if(passWord.equals(user.getPassWord().trim())) {
                // 步骤4：生成唯一token（UUID方式）
                String token = IDUtils.makeIDByUUID();
                // 步骤5：将token与用户ID存入缓存（实现会话管理）
                cacheHandle.addUserCache(token, user.getId());
                // 步骤6：返回登录成功及token
                return R.success("登录成功", token);
            }else {
                return R.error("输入的密码错误");
            }
        }
    }

    /**
     * 用户退出登录
     * @param token 用户登录令牌
     * @return 退出结果
     */
    @RequestMapping("/exit")
    @ResponseBody
    public R exit(String token) {

        Log.info("用户退出系统并移除登录信息");

        // 从缓存中移除用户的登录信息
        cacheHandle.removeUserCache(token);

        return R.success();
    }

    /**
     * 获取当前登录用户信息
     * @param token 用户登录令牌
     * @return 用户信息
     */
    @GetMapping("/info")
    @ResponseBody
    public R info(String token){

        // 根据token从缓存获取用户ID，再查询完整用户信息
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        return R.successData(user);
    }

    /**
     * 修改用户信息
     * @param user 用户实体（包含要修改的字段）
     * @return 修改结果
     */
    @PostMapping("/info")
    @ResponseBody
    public R info(Users user){

        Log.info("修改用户信息，{}", user);

        usersService.update(user);

        return R.success();
    }

    /**
     * 验证原始密码是否正确
     * @param oldPwd 输入的原始密码
     * @param token 用户登录令牌
     * @return 验证结果
     */
    @RequestMapping("/checkPwd")
    @ResponseBody
    public R checkPwd(String oldPwd, String token) {

        // 获取当前用户信息
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        // 对比原始密码
        if(oldPwd.equals(user.getPassWord())) {
            return R.success();
        }else {
            return R.warn("原始密码和输入密码不一致");
        }
    }

    /**
     * 修改用户密码
     * @param token 用户登录令牌
     * @param password 新密码
     * @return 修改结果
     */
    @PostMapping("/pwd")
    @ResponseBody
    public R pwd(String token, String password) {

        Log.info("修改用户密码，{}", password);

        // 获取当前用户
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        // 更新密码
        user.setPassWord(password);
        usersService.update(user);

        return R.success();
    }
}