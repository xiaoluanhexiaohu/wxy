package com.rabbiter.association.controller;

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
import com.rabbiter.association.utils.DateUtils;
import com.rabbiter.association.utils.IDUtils;
import com.rabbiter.association.msg.R;
import com.rabbiter.association.msg.PageData;

import com.rabbiter.association.entity.Notices;
import com.rabbiter.association.service.NoticesService;
import com.rabbiter.association.utils.StringUtils;

/**
 * 通知记录控制器
 * 处理系统通知与社团活动通知相关的页面跳转与数据请求
 * 对应数据库表：notices（通知信息表）
 *
 * 权限说明：
 * - 系统管理员：可新增、删除、查询所有通知（系统级通知 + 社团级通知），拥有全局通知管理权限
 * - 活动管理员：仅能对自己负责的社团活动发布通知、删除自己所发的通知、查看相关通知
 * - 普通用户：仅能在首页查看系统通知及与自己相关的活动通知，无新增/删除权限
 *
 * 数据区分：
 * - team_id 字段为空时，表示该通知为系统级公告（面向全体用户）
 * - team_id 非空时，表示该通知为社团级通知（关联特定社团）
 */
@Controller
@RequestMapping("/notices")
public class NoticesController extends BaseController {

    protected static final Logger Log = LoggerFactory.getLogger(NoticesController.class);

    // 缓存处理组件，用于从 token 获取登录用户信息
    @Autowired
    private CacheHandle cacheHandle;

    // 通知业务层组件
    @Autowired
    private NoticesService noticesService;

    // 用户业务层组件
    @Autowired
    private UsersService usersService;

    /**
     * 通知管理页面跳转
     * @return 页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/Notices";
    }

    /**
     * 根据 ID 查询单条通知详细信息
     * @param id 通知 ID
     * @return 包含通知实体的响应结果
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定通知记录，ID：{}", id);
        Notices notices = noticesService.getOne(id);
        return R.successData(notices);
    }

    /**
     * 分页条件查询通知信息（带权限过滤）
     *
     * 权限逻辑：
     * 1. 通过 token 校验登录状态，未登录则返回错误
     * 2. 若当前用户为系统管理员（type == 0），调用 getPageAll 方法查询全部通知
     *    （包含系统级通知及所有社团的通知）
     * 3. 若当前用户为非管理员（type != 0），调用 getPageById 方法，
     *    仅返回与该用户相关的通知（系统级通知 + 用户所在社团的通知）
     * 4. 支持按通知标题和社团名称进行模糊筛选
     *
     * @param pageIndex 当前页码
     * @param pageSize  每页条数
     * @param token     用户登录凭证
     * @param title     通知标题筛选条件（可选）
     * @param teamName  社团名称筛选条件（可选）
     * @return 分页数据响应
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize,
                          String token, String title, String teamName) {
        // 从缓存获取当前登录用户
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));
        if (ObjectUtils.isEmpty(user)) {
            return R.error("登录信息不存在，请重新登录");
        }

        // 根据用户角色分支调用不同数据范围的服务方法
        if (user.getType() == 0) { // 系统管理员：查看全部通知（全局监督）
            Log.info("分页查找通知记录（系统管理员），当前页码：{}，每页数据量：{}, 通知标题：{}，社团名称：{}",
                    pageIndex, pageSize, title, teamName);
            PageData page = noticesService.getPageAll(pageIndex, pageSize, title, teamName);
            return R.successData(page);
        } else { // 非管理员：仅查看与自己相关的通知（系统级 + 所在社团）
            Log.info("分页查找指定用户相关通知记录，当前页码：{}，每页数据量：{}, 通知标题：{}，社团名称：{}",
                    pageIndex, pageSize, title, teamName);
            PageData page = noticesService.getPageById(pageIndex, pageSize, user.getId(), title, teamName);
            return R.successData(page);
        }
    }

    /**
     * 新增通知（系统管理员或活动管理员可操作）
     *
     * 功能说明：
     * 1. 自动生成唯一通知 ID 和创建时间
     * 2. 若前端传递的 teamId 为空字符串，则将其设置为 null，
     *    表示该通知为系统级公告（面向全体用户）
     * 3. 若 teamId 非空，则表示该通知关联特定社团（社团级通知）
     * 4. 调用业务层进行持久化
     *
     * @param notices 通知实体对象
     * @return 成功响应
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(Notices notices) {
        // 生成唯一通知 ID
        notices.setId(IDUtils.makeIDByCurrent());
        // 设置创建时间为当前日期（格式：yyyy-MM-dd）
        notices.setCreateTime(DateUtils.getNowDate("yyyy-MM-dd"));

        // 关键逻辑：若 teamId 为空字符串，则设为 null，标识为系统级通知
        if (StringUtils.isNullOrEmpty(notices.getTeamId())) {
            notices.setTeamId(null);
        }

        Log.info("添加通知记录，传入参数：{}", notices);
        noticesService.add(notices);
        return R.success();
    }

    /**
     * 修改通知信息（系统管理员或通知发布者可操作）
     * @param notices 通知实体对象
     * @return 成功响应
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(Notices notices) {
        Log.info("修改通知记录，传入参数：{}", notices);
        noticesService.update(notices);
        return R.success();
    }

    /**
     * 删除通知（系统管理员或通知发布者可操作）
     * 系统管理员可删除任意通知（全局清理权限）
     * 活动管理员仅能删除自己所发布的通知
     *
     * @param id 要删除的通知 ID
     * @return 成功响应
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        Log.info("删除通知记录, ID:{}", id);
        Notices notices = noticesService.getOne(id);
        noticesService.delete(notices);
        return R.success();
    }
}