package com.rabbiter.association.controller;

import com.rabbiter.association.service.MembersService;
import com.rabbiter.association.service.UsersService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.ObjectUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.rabbiter.association.entity.Users;
import com.rabbiter.association.handle.CacheHandle;
import com.rabbiter.association.utils.IDUtils;
import com.rabbiter.association.msg.R;
import com.rabbiter.association.msg.PageData;

import com.rabbiter.association.entity.Members;

/**
 * 成员信息控制器
 * 处理社团成员相关的页面跳转与数据请求
 * 对应数据库表：members（成员关系表，关联用户与社团）
 *
 * 权限说明：
 * - 系统管理员：可查看全部社团的所有成员，可移除任意成员（但不能移除社团团长）
 * - 活动管理员：仅能查看自己所管理社团的成员，可移除成员（同样不能移除团长）
 * - 普通用户：无此模块访问权限
 */
@Controller
@RequestMapping("/members")
public class MembersController extends BaseController {

    protected static final Logger Log = LoggerFactory.getLogger(MembersController.class);

    // 缓存处理组件，用于从token获取登录用户信息
    @Autowired
    private CacheHandle cacheHandle;

    // 用户业务层组件
    @Autowired
    private UsersService usersService;

    // 成员业务层组件
    @Autowired
    private MembersService membersService;

    /**
     * 成员管理页面跳转
     * @return 页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/Members";
    }

    /**
     * 根据ID查询单条成员记录详情
     * @param id 成员关系ID
     * @return 包含成员实体的响应结果
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定成员信息，ID：{}", id);
        Members members = membersService.getOne(id);
        return R.successData(members);
    }

    /**
     * 分页条件查询成员信息（带权限过滤）
     *
     * 权限逻辑：
     * 1. 通过 token 校验登录状态，未登录则返回错误
     * 2. 若当前用户为系统管理员（type == 0），调用 getPageAll 方法查询全部成员记录
     * 3. 若当前用户为活动管理员（type == 1），调用 getPageByManId 方法，
     *    仅查询当前用户所管理社团的成员记录（数据范围限定）
     * 4. 支持按社团名称和用户姓名进行模糊筛选
     *
     * @param pageIndex 当前页码
     * @param pageSize  每页条数
     * @param token     用户登录凭证
     * @param teamName  社团名称筛选条件（可选）
     * @param userName  用户姓名筛选条件（可选）
     * @return 分页数据响应
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize,
                          String token, String teamName, String userName) {
        // 从缓存获取当前登录用户
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));
        if (ObjectUtils.isEmpty(user)) {
            return R.error("登录信息不存在，请重新登录");
        }

        // 根据用户角色分支调用不同数据范围的服务方法
        if (user.getType() == 0) { // 系统管理员：查看全部
            Log.info("分页查找成员信息（系统管理员），当前页码：{}，每页数据量：{}, 团队名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);
            PageData page = membersService.getPageAll(pageIndex, pageSize, teamName, userName);
            return R.successData(page);
        } else { // 活动管理员：仅查看自己管理的社团成员
            Log.info("分页查找成员信息（活动管理员），当前页码：{}，每页数据量：{}, 团队名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);
            PageData page = membersService.getPageByManId(pageIndex, pageSize, user.getId(), teamName, userName);
            return R.successData(page);
        }
    }

    /**
     * 添加成员关系记录
     * 通常由社团审批通过或系统管理员直接添加时调用
     * @param members 成员实体（包含用户ID和社团ID）
     * @return 成功响应
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(Members members) {
        // 生成唯一关系ID
        members.setId(IDUtils.makeIDByCurrent());
        Log.info("添加成员信息，传入参数：{}", members);
        membersService.add(members);
        return R.success();
    }

    /**
     * 修改成员信息（如更新角色、备注等）
     * @param members 成员实体
     * @return 成功响应
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(Members members) {
        Log.info("修改成员信息，传入参数：{}", members);
        membersService.update(members);
        return R.success();
    }

    /**
     * 移除社团成员（系统管理员或该社团的团长可操作）
     *
     * 业务约束：
     * 1. 若待移除的用户是该社团的团长（活动管理员），则禁止移除，返回警告信息
     * 2. 该约束保证了社团至少有一位负责人，防止社团无人管理的异常状态
     *
     * @param id 成员关系ID
     * @return 成功或警告响应
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        // 根据ID获取成员关系记录
        Members members = membersService.getOne(id);

        // 核心业务校验：判断该成员是否为其所属社团的团长
        if (membersService.isManager(members.getTeamId(), members.getUserId())) {
            return R.warn("社团管理员无法移除");
        } else {
            Log.info("删除成员信息, ID:{}", id);
            membersService.delete(members);
            return R.success();
        }
    }
}