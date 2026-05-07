package com.rabbiter.association.controller;

import com.rabbiter.association.service.TeamTypesService;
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

import com.rabbiter.association.entity.TeamTypes;

import java.util.List;

/**
 * 社团类型控制器
 * 处理社团类型相关的页面跳转与数据请求
 * 对应数据库表：team_types（社团类型表）
 *
 * 权限说明：
 * - 本模块功能仅对系统管理员开放，活动管理员与普通用户无访问权限
 * - 系统管理员可对社团类型进行增、删、改、查操作
 * - 删除类型时，系统会校验该类型下是否已存在关联社团，若有则禁止删除
 */
@Controller
@RequestMapping("/teamTypes")
public class TeamTypesController extends BaseController {

    // 日志记录对象，用于追踪接口调用情况
    protected static final Logger Log = LoggerFactory.getLogger(TeamTypesController.class);

    // 注入社团类型业务层对象
    @Autowired
    private TeamTypesService teamTypesService;

    /**
     * 社团类型管理页面跳转
     * @return 页面路径
     */
    @RequestMapping("")
    public String index() {
        return "pages/TeamTypes";
    }

    /**
     * 获取全部社团类型列表（不分页）
     * 主要用于前端下拉选择框的数据源填充
     * @return 包含类型列表的统一响应结果
     */
    @GetMapping("/all")
    @ResponseBody
    public R getAll() {
        Log.info("查看全部的社团类型信息");
        List<TeamTypes> list = teamTypesService.getAll();
        return R.successData(list);
    }

    /**
     * 根据ID查询单条社团类型信息
     * @param id 类型ID
     * @return 包含类型实体对象的响应结果
     */
    @GetMapping("/info")
    @ResponseBody
    public R getInfo(String id) {
        Log.info("查找指定社团类型，ID：{}", id);
        TeamTypes teamTypes = teamTypesService.getOne(id);
        return R.successData(teamTypes);
    }

    /**
     * 分页条件查询社团类型列表
     * 支持模糊查询（根据名称等字段）
     * @param pageIndex 当前页码
     * @param pageSize  每页条数
     * @param teamTypes 查询条件对象
     * @return 分页数据响应
     */
    @GetMapping("/page")
    @ResponseBody
    public R getPageInfos(Long pageIndex, Long pageSize, TeamTypes teamTypes) {
        Log.info("分页查找社团类型，当前页码：{}，每页数据量：{}, 模糊查询，附加参数：{}",
                pageIndex, pageSize, teamTypes);
        PageData page = teamTypesService.getPageInfo(pageIndex, pageSize, teamTypes);
        return R.successData(page);
    }

    /**
     * 新增社团类型（仅系统管理员可操作）
     * 功能说明：
     * 1. 自动生成基于时间戳的唯一ID
     * 2. 自动填充创建时间为当前系统时间
     * 3. 调用业务层进行持久化
     *
     * @param teamTypes 类型实体对象（前端传递类型名称等）
     * @return 成功响应
     */
    @PostMapping("/add")
    @ResponseBody
    public R addInfo(TeamTypes teamTypes) {
        // 生成唯一主键
        teamTypes.setId(IDUtils.makeIDByCurrent());
        // 设置创建时间
        teamTypes.setCreateTime(DateUtils.getNowDate());

        Log.info("添加社团类型，传入参数：{}", teamTypes);

        teamTypesService.add(teamTypes);
        return R.success();
    }

    /**
     * 修改社团类型信息（仅系统管理员可操作）
     * @param teamTypes 类型实体对象
     * @return 成功响应
     */
    @PostMapping("/upd")
    @ResponseBody
    public R updInfo(TeamTypes teamTypes) {
        Log.info("修改社团类型，传入参数：{}", teamTypes);
        teamTypesService.update(teamTypes);
        return R.success();
    }

    /**
     * 删除社团类型（仅系统管理员可操作）
     * 删除前会校验该类型下是否存在关联社团，若存在则禁止删除并返回警告信息
     * @param id 要删除的类型ID
     * @return 成功或警告响应
     */
    @PostMapping("/del")
    @ResponseBody
    public R delInfo(String id) {
        // 业务层校验是否可删除：查询该类型下是否已有社团引用
        if (teamTypesService.isRemove(id)) {
            Log.info("删除社团类型, ID:{}", id);
            TeamTypes teamTypes = teamTypesService.getOne(id);
            teamTypesService.delete(teamTypes);
            return R.success();
        } else {
            return R.warn("存在关联社团，无法移除");
        }
    }
}