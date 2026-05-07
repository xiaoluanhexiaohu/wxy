package com.rabbiter.association.controller;

import com.rabbiter.association.service.TeamsService;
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

import com.rabbiter.association.entity.Teams;

import java.util.List;

/**
 * 社团信息控制器
 * 处理社团相关的页面跳转与数据请求
 * 对应数据库表：teams（社团信息表）
 *
 * 权限说明：
 * - 系统管理员：可查看/新增/修改/删除所有社团，不受任何数据过滤限制
 * - 活动管理员：仅能查看自己管理的社团（分页查询时会自动过滤），可修改所管社团信息（但修改团长时需校验新团长身份）
 * - 普通用户：仅能查看全部社团列表或搜索社团（/all 和 /page 接口），无增删改权限（需由前端配合隐藏按钮，后端未额外拦截）
 */
@Controller
@RequestMapping("/teams")
public class TeamsController extends BaseController {

    protected static final Logger Log = LoggerFactory.getLogger(TeamsController.class);

    @Autowired
    private CacheHandle cacheHandle;

    @Autowired
    private UsersService usersService;

    @Autowired
    private TeamsService teamsService;

    /**
     * 社团管理页面跳转
     * @return 社团管理页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/Teams";
    }

    /**
     * 根据社团ID查询单条社团详细信息
     * 所有角色均可调用（前端根据角色控制是否显示详情按钮）
     * @param id 社团ID
     * @return 包含社团实体对象的统一响应结果
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定社团信息，ID：{}", id);
        Teams teams = teamsService.getOne(id);
        return R.successData(teams);
    }

    /**
     * 获取全部社团列表（不分页）
     * 主要用于普通用户的社团浏览页面，或下拉选择框数据源
     * 所有角色均可访问
     * @return 包含社团列表的统一响应结果
     */
    @GetMapping("/all")
    @ResponseBody
    public R getAll() {
        Log.info("获取全部的社团");
        List<Teams> list = teamsService.getAll();
        return R.successData(list);
    }

    /**
     * 根据团长ID查询其负责的社团列表
     * 主要用于活动管理员登录后获取自己所管理的社团清单
     * @param manId 团长ID（即活动管理员的用户ID）
     * @return 社团列表
     */
    @GetMapping("/man")
    @ResponseBody
    public R getListByManId(String manId) {
        Log.info("获取指定社团管理员相关的社团列表");
        List<Teams> list = teamsService.getListByManId(manId);
        return R.successData(list);
    }

    /**
     * 分页条件查询社团信息（带权限过滤）
     *
     * 权限逻辑：
     * 1. 通过 token 获取当前登录用户信息，若未登录则返回错误
     * 2. 若当前用户为活动管理员（user.type == 1），则强制将查询条件中的 manager 字段
     *    设置为当前用户ID，确保只能看到自己管理的社团
     * 3. 系统管理员（user.type == 0）无此限制，可查看全部社团
     * 4. 普通用户（user.type == 2）调用此接口时不会被强制过滤，但前端可能仅允许查看
     *
     * @param pageIndex 当前页码
     * @param pageSize  每页条数
     * @param token     用户登录凭证
     * @param teams     查询条件对象（可包含社团名称模糊匹配等）
     * @return 分页数据
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize,
                          String token, Teams teams) {
        // 从缓存中获取当前登录用户信息
        Users user = usersService.getOne(cacheHandle.getUserInfoCache(token));

        if (ObjectUtils.isEmpty(user)) {
            return R.error("登录信息不存在，请重新登录");
        }

        // 关键权限过滤：若当前用户为活动管理员（type=1），则只查询其管理的社团
        if (user.getType() == 1) {
            teams.setManager(user.getId());
        }

        Log.info("分页查找社团信息，当前页码：{}，每页数据量：{}, 模糊查询，附加参数：{}",
                pageIndex, pageSize, teams);

        PageData page = teamsService.getPageInfo(pageIndex, pageSize, teams);
        return R.successData(page);
    }

    /**
     * 新增社团（仅系统管理员可操作）
     * 功能说明：
     * 1. 自动生成基于时间戳的唯一社团ID
     * 2. 设置社团创建时间为当前日期（格式：yyyy-MM-dd）
     * 3. 调用业务层新增方法，内部会校验指定的团长ID是否为有效的活动管理员
     *
     * @param teams 社团实体对象（前端传递社团名称、类型、团长ID等）
     * @return 成功返回success，若团长ID无效则返回error
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(Teams teams) {
        // 生成唯一社团ID
        teams.setId(IDUtils.makeIDByCurrent());
        // 设置创建时间
        teams.setCreateTime(DateUtils.getNowDate("yyyy-MM-dd"));

        Log.info("添加社团信息，传入参数：{}", teams);

        // 业务层校验团长ID合法性，返回受影响行数，0表示团长ID无效
        int count = teamsService.addTeams(teams);
        if (count == 0) {
            return R.error("社团团长ID无效");
        }
        return R.success();
    }

    /**
     * 修改社团信息（系统管理员或该社团的团长可操作）
     * 说明：
     * 1. 可修改社团名称、类型、团长等信息
     * 2. 修改团长时同样会校验新团长ID是否为有效的活动管理员
     * 3. 前端需根据用户角色判断是否显示编辑按钮（系统管理员可编辑所有，团长仅可编辑自己负责的）
     *
     * @param teams 社团实体对象
     * @return 成功返回success，若新团长ID无效则返回error
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(Teams teams) {
        Log.info("修改社团信息，传入参数：{}", teams);

        int count = teamsService.updateTeams(teams);
        if (count == 0) {
            return R.error("社团团长ID无效");
        }
        return R.success();
    }

    /**
     * 删除社团（仅系统管理员可操作）
     * 删除操作属于高危操作，建议前端仅对系统管理员开放删除按钮
     *
     * @param id 要删除的社团ID
     * @return 成功响应
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        Log.info("删除社团信息, ID:{}", id);
        Teams teams = teamsService.getOne(id);
        teamsService.delete(teams);
        return R.success();
    }
}