package com.rabbiter.association.controller;

import com.rabbiter.association.service.ApplyLogsService;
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

import com.rabbiter.association.entity.ApplyLogs;

/**
 * 系统请求响应控制器
 * 申请记录（处理用户报名社团/活动的申请）
 */
@Controller
@RequestMapping("/applyLogs")
public class ApplyLogsController extends BaseController {

    protected static final Logger Log = LoggerFactory.getLogger(ApplyLogsController.class);

    @Autowired
    private CacheHandle cacheHandle;      // 缓存处理（管理token与用户信息）

    @Autowired
    private UsersService usersService;    // 用户服务

    @Autowired
    private ApplyLogsService applyLogsService;  // 申请记录服务

    /**
     * 跳转到申请记录管理页面
     */
    @RequestMapping("")
    public String index() {
        return "pages/ApplyLogs";
    }

    /**
     * 根据ID查询单条申请记录
     * @param id 申请记录ID
     * @return 申请记录信息
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {

        Log.info("查找指定申请记录，ID：{}", id);

        ApplyLogs applyLogs = applyLogsService.getOne(id);

        return R.successData(applyLogs);
    }

    /**
     * 分页查询申请记录（根据用户角色返回不同数据）
     * @param pageIndex 当前页码
     * @param pageSize 每页数据量
     * @param token 用户登录令牌
     * @param teamName 社团名称（模糊查询）
     * @param userName 用户姓名（模糊查询）
     * @return 分页数据
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize,
                          String token, String teamName, String userName) {

        // 根据token获取当前登录用户
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        // 验证用户是否登录
        if(ObjectUtils.isEmpty(user)) {
            return R.error("登录信息不存在，请重新登录");
        }

        // 用户类型：0-系统管理员
        if (user.getType() == 0) {
            // 系统管理员：查看所有申请记录
            Log.info("分页查看全部申请记录，当前页码：{}，每页数据量：{}, 社团名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);

            PageData page = applyLogsService.getPageInfo(pageIndex, pageSize, null, teamName, userName);
            return R.successData(page);

        }
        // 用户类型：1-活动管理员（社团管理员）
        else if (user.getType() == 1) {
            // 活动管理员：只查看所管理社团的申请记录
            Log.info("社团管理员查看申请记录，当前页码：{}，每页数据量：{}, 社团名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);

            PageData page = applyLogsService.getManPageInfo(pageIndex, pageSize, user.getId(), teamName, userName);
            return R.successData(page);

        }
        // 用户类型：2-普通用户
        else {
            // 普通用户：只查看自己的申请记录
            Log.info("分页用户相关申请记录，当前页码：{}，每页数据量：{}, 社团名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);

            PageData page = applyLogsService.getPageInfo(pageIndex, pageSize, user.getId(), teamName, null);
            return R.successData(page);
        }
    }

    /**
     * 【活动报名接口】用户提交社团/活动报名申请
     * @param token 用户登录令牌
     * @param applyLogs 申请记录实体（包含社团ID teamId）
     * @return 报名结果
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(String token, ApplyLogs applyLogs) {

        // 步骤1：根据token获取当前登录用户信息
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        // 步骤2：检查用户是否已经提交过申请（防止重复申请）
        // isApply(userId, teamId) 判断用户是否已对该社团提交过申请
        if(applyLogsService.isApply(user.getId(), applyLogs.getTeamId())){

            // 步骤3：生成唯一ID
            applyLogs.setId(IDUtils.makeIDByCurrent());
            // 步骤4：设置申请人用户ID
            applyLogs.setUserId(user.getId());
            // 步骤5：设置申请创建时间
            applyLogs.setCreateTime(DateUtils.getNowDate());
            // 步骤5.5：设置申请状态（默认：待审核）
            applyLogs.setStatus(0);  // 0-待审核

            Log.info("添加申请记录，传入参数：{}", applyLogs);

            // 步骤6：保存申请记录到数据库
            applyLogsService.add(applyLogs);

            // 步骤7：返回报名成功
            return R.success();
        }else{
            // 用户已有未处理的申请，返回警告
            return R.warn("申请审核中，请耐心等待");
        }
    }

    /**
     * 修改申请记录（如更新审核状态）
     * @param applyLogs 申请记录实体
     * @return 修改结果
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(ApplyLogs applyLogs) {

        Log.info("修改申请记录，传入参数：{}", applyLogs);
        // 调用业务层执行状态更新，若状态为“通过”则自动触发成员添加逻辑
        applyLogsService.update(applyLogs);

        return R.success();
    }

    /**
     * 删除申请记录
     * @param id 申请记录ID
     * @return 删除结果
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {

        Log.info("删除申请记录, ID:{}", id);

        ApplyLogs applyLogs = applyLogsService.getOne(id);
        applyLogsService.delete(applyLogs);

        return R.success();
    }
}