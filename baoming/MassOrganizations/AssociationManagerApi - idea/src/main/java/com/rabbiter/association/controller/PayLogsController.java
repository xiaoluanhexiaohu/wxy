package com.rabbiter.association.controller;

import com.rabbiter.association.service.PayLogsService;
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

import com.rabbiter.association.entity.PayLogs;

/**
 * 缴费记录控制器
 * 处理社团活动相关的费用缴纳记录
 * 对应数据库表：pay_logs（缴费记录表）
 *
 * 权限说明：
 * - 系统管理员：可查看全系统所有缴费记录，用于整体财务监督与对账
 * - 活动管理员：可新增缴费记录，并查看自己所管理社团相关的缴费明细
 * - 普通用户：仅可查看本人的缴费记录，了解个人缴费情况
 *
 * 数据隔离：
 * - 分页查询时，系统管理员调用 getPageInfo(userId=null) 获取全部记录
 * - 活动管理员调用 getManPageInfo 获取所管社团的缴费记录
 * - 普通用户调用 getPageInfo(userId=当前用户ID) 获取个人记录
 */
@Controller
@RequestMapping("/payLogs")
public class PayLogsController extends BaseController {

    protected static final Logger Log = LoggerFactory.getLogger(PayLogsController.class);

    // 缓存处理组件，用于从 token 获取登录用户信息
    @Autowired
    private CacheHandle cacheHandle;

    // 用户业务层组件
    @Autowired
    private UsersService usersService;

    // 缴费记录业务层组件
    @Autowired
    private PayLogsService payLogsService;

    /**
     * 缴费记录管理页面跳转
     * @return 页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/PayLogs";
    }

    /**
     * 根据 ID 查询单条缴费记录详情
     * @param id 缴费记录 ID
     * @return 包含缴费实体的响应结果
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定缴费记录，ID：{}", id);
        PayLogs payLogs = payLogsService.getOne(id);
        return R.successData(payLogs);
    }

    /**
     * 分页条件查询缴费记录（带权限过滤）
     *
     * 权限逻辑：
     * 1. 通过 token 校验登录状态，未登录则返回错误
     * 2. 系统管理员（type == 0）：调用 getPageInfo 且 userId 传 null，查看全部缴费记录
     * 3. 活动管理员（type == 1）：调用 getManPageInfo 方法，仅返回其所管理社团的缴费记录
     * 4. 普通用户（type == 2）：调用 getPageInfo 且 userId 传当前用户 ID，仅查看个人缴费记录
     * 5. 支持按社团名称和用户姓名进行模糊筛选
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
        if (user.getType() == 0) {
            // 系统管理员：查看全部缴费记录（全局财务监督）
            Log.info("分页查看全部缴费记录（系统管理员），当前页码：{}，每页数据量：{}, 团队名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);
            PageData page = payLogsService.getPageInfo(pageIndex, pageSize, null, teamName, userName);
            return R.successData(page);
        } else if (user.getType() == 1) {
            // 活动管理员：查看所管理社团的缴费记录
            Log.info("团队管理员查看缴费记录，当前页码：{}，每页数据量：{}, 团队名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);
            PageData page = payLogsService.getManPageInfo(pageIndex, pageSize, user.getId(), teamName, userName);
            return R.successData(page);
        } else {
            // 普通用户：仅查看个人的缴费记录
            Log.info("普通用户查看个人缴费记录，当前页码：{}，每页数据量：{}, 团队名称：{}，用户姓名：{}",
                    pageIndex, pageSize, teamName, userName);
            PageData page = payLogsService.getPageInfo(pageIndex, pageSize, user.getId(), teamName, null);
            return R.successData(page);
        }
    }

    /**
     * 新增缴费记录（活动管理员可为其社团成员登记缴费）
     * 系统管理员通常不直接操作此接口，但接口层未做严格限制（前端控制）
     *
     * @param payLogs 缴费记录实体（包含缴费用户 ID、社团 ID、金额等）
     * @return 成功响应
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(PayLogs payLogs) {
        // 生成唯一缴费记录 ID
        payLogs.setId(IDUtils.makeIDByCurrent());
        // 设置缴费创建时间为当前系统时间
        payLogs.setCreateTime(DateUtils.getNowDate());

        Log.info("添加缴费记录，传入参数：{}", payLogs);
        payLogsService.add(payLogs);
        return R.success();
    }

    /**
     * 修改缴费记录（如更正缴费金额或状态）
     * @param payLogs 缴费记录实体
     * @return 成功响应
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(PayLogs payLogs) {
        Log.info("修改缴费记录，传入参数：{}", payLogs);
        payLogsService.update(payLogs);
        return R.success();
    }

    /**
     * 删除缴费记录（通常仅系统管理员有权限清理错误记录）
     * @param id 缴费记录 ID
     * @return 成功响应
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        Log.info("删除缴费记录, ID:{}", id);
        PayLogs payLogs = payLogsService.getOne(id);
        payLogsService.delete(payLogs);
        return R.success();
    }
}