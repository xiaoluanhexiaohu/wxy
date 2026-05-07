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
import com.rabbiter.association.utils.IDUtils;
import com.rabbiter.association.msg.R;
import com.rabbiter.association.msg.PageData;

import com.rabbiter.association.entity.Activities;
import com.rabbiter.association.service.ActivitiesService;

/**
 * 活动信息控制器
 * 处理社团活动相关的页面跳转与数据请求
 * 对应数据库表：activities（活动信息表）
 *
 * 权限说明：
 * - 系统管理员：可查看全部活动，可删除任意活动（全局监督与清理）
 * - 活动管理员：可新增自己所管社团的活动，查看所管社团的活动及报名详情，也可报名参加
 * - 普通用户：可查看已加入社团的活动并报名参加
 *
 * 数据过滤：
 * - 分页查询时，系统管理员调用 getPageAll 查看全部活动
 * - 非管理员调用 getPageByUserId，仅返回用户有权查看的活动（所属社团或已参与）
 */
@Controller
@RequestMapping("/activities")
public class ActivitiesController extends BaseController {

    protected static final Logger Log = LoggerFactory.getLogger(ActivitiesController.class);

    // 缓存处理组件，用于从token获取登录用户信息
    @Autowired
    private CacheHandle cacheHandle;

    // 用户业务层组件
    @Autowired
    private UsersService usersService;

    // 活动业务层组件
    @Autowired
    private ActivitiesService activitiesService;

    /**
     * 活动管理页面跳转
     * @return 页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/Activities";
    }

    /**
     * 根据ID查询单条活动详细信息
     * 所有角色均可调用（详情展示权限由前端配合数据过滤控制）
     * @param id 活动ID
     * @return 包含活动实体的响应结果
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定活动信息，ID：{}", id);
        Activities activities = activitiesService.getOne(id);
        return R.successData(activities);
    }

    /**
     * 分页条件查询活动信息（带权限过滤）
     *
     * 权限逻辑：
     * 1. 通过 token 校验登录状态，未登录则返回错误
     * 2. 若当前用户为系统管理员（type == 0），调用 getPageAll 方法查询全部活动记录
     * 3. 若当前用户为活动管理员或普通用户（type != 0），调用 getPageByUserId 方法，
     *    仅返回与该用户相关的活动（所管理社团的活动 或 已加入社团的活动）
     * 4. 支持按社团名称和活动名称进行模糊筛选
     *
     * @param pageIndex  当前页码
     * @param pageSize   每页条数
     * @param token      用户登录凭证
     * @param teamName   社团名称筛选条件（可选）
     * @param activeName 活动名称筛选条件（可选）
     * @return 分页数据响应
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize,
                          String token, String teamName, String activeName) {
        // 从缓存获取当前登录用户
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));
        if (ObjectUtils.isEmpty(user)) {
            return R.error("登录信息不存在，请重新登录");
        }

        // 根据用户角色分支调用不同数据范围的服务方法
        if (user.getType() == 0) { // 系统管理员：查看全部活动（全系统监督）
            Log.info("分页查找活动信息（系统管理员），当前页码：{}，每页数据量：{}, 社团名称：{}，活动名称：{}",
                    pageIndex, pageSize, teamName, activeName);
            PageData page = activitiesService.getPageAll(pageIndex, pageSize, teamName, activeName);
            return R.successData(page);
        } else { // 活动管理员或普通用户：仅查看与自己相关的活动
            Log.info("分页查找活动信息（非管理员），当前页码：{}，每页数据量：{}, 社团名称：{}，活动名称：{}",
                    pageIndex, pageSize, teamName, activeName);
            PageData page = activitiesService.getPageByUserId(pageIndex, pageSize, user.getId(), teamName, activeName);
            return R.successData(page);
        }
    }

    /**
     * 新增活动（活动管理员可为自己管理的社团创建活动）
     * 系统管理员通常不直接创建活动，但接口层面未做严格限制（前端控制）
     * @param activities 活动实体对象（包含活动名称、时间、地点、所属社团ID等）
     * @return 成功响应
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(Activities activities) {
        // 生成唯一活动ID
        activities.setId(IDUtils.makeIDByCurrent());
        Log.info("添加活动信息，传入参数：{}", activities);
        activitiesService.add(activities);
        return R.success();
    }

    /**
     * 修改活动信息（活动管理员或系统管理员可操作）
     * @param activities 活动实体对象
     * @return 成功响应
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(Activities activities) {
        Log.info("修改活动信息，传入参数：{}", activities);
        activitiesService.update(activities);
        return R.success();
    }

    /**
     * 删除活动（仅系统管理员可操作）
     * 用于全局清理违规或过期的活动，属于最高权限操作
     * 活动管理员无删除活动的权限，只能管理活动状态或成员
     *
     * @param id 要删除的活动ID
     * @return 成功响应
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        Log.info("删除活动信息, ID:{}", id);
        Activities activities = activitiesService.getOne(id);
        activitiesService.delete(activities);
        return R.success();
    }
}