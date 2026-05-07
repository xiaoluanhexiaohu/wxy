package com.rabbiter.association.controller;

import com.rabbiter.association.service.UsersService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.rabbiter.association.utils.DateUtils;
import com.rabbiter.association.utils.IDUtils;
import com.rabbiter.association.msg.R;
import com.rabbiter.association.msg.PageData;

import com.rabbiter.association.entity.Users;

/**
 * 系统用户控制器
 * 处理系统用户相关的页面跳转与数据请求
 * 对应数据库表：users（系统用户表）
 */
@Controller
@RequestMapping("/users")
public class UsersController extends BaseController {

    // 日志记录对象，用于打印接口调用日志
    protected static final Logger Log = LoggerFactory.getLogger(UsersController.class);

    // 注入用户业务层对象
    @Autowired
    private UsersService usersService;

    /**
     * 页面跳转请求
     * 跳转到系统用户管理页面
     * @return 页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/Users";
    }

    /**
     * 根据ID查询单条用户信息
     * @param id 用户ID
     * @return 统一响应结果 R
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定系统用户，ID：{}", id);
        Users users = usersService.getOne(id);
        return R.successData(users);
    }

    /**
     * 分页条件查询用户列表
     * @param pageIndex 当前页码
     * @param pageSize 每页条数
     * @param users 查询条件对象
     * @return 统一分页响应结果
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize, Users users) {
        Log.info("分页查找系统用户，当前页码：{}，每页数据量：{}, 模糊查询，附加参数：{}",
                pageIndex, pageSize, users);
        PageData page = usersService.getPageInfo(pageIndex, pageSize, users);
        return R.successData(page);
    }

    /**
     * 添加系统用户
     * 先校验账号是否重复，不重复则生成ID和创建时间
     * @param users 用户实体对象
     * @return 统一响应结果
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(Users users) {
        // 判断账号是否已存在
        if(usersService.getUserByUserName(users.getUserName()) == null){
            // 生成唯一ID
            users.setId(IDUtils.makeIDByCurrent());
            // 设置创建时间
            users.setCreateTime(DateUtils.getNowDate());

            Log.info("添加系统用户，传入参数：{}", users);
            usersService.add(users);
            return R.success();
        }else{
            return R.warn("用户账号已存在，请重新输入");
        }
    }

    /**
     * 修改系统用户信息
     * @param users 用户实体对象
     * @return 统一响应结果
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(Users users) {
        Log.info("修改系统用户，传入参数：{}", users);
        usersService.update(users);
        return R.success();
    }

    /**
     * 删除系统用户
     * 删除前校验是否存在关联社团，有则不允许删除
     * @param id 用户ID
     * @return 统一响应结果
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        // 校验用户是否可以删除（无关联数据）
        if(usersService.isRemove(id)){
            Log.info("删除系统用户, ID:{}", id);
            Users users = usersService.getOne(id);
            usersService.delete(users);
            return R.success();
        }else{
            return R.warn("用户存在关联社团，无法移除");
        }
    }
}