<!--
 * @Description: 左侧菜单栏组件
 * @Author: Rabbiter
 * @Date: 2022-06-11 13:41:22
-->
<template>
  <!-- 左侧边栏容器 -->
  <el-aside class="fater-left">
      <!-- 
        Element UI 菜单组件
        active-text-color: 菜单项激活时的文字颜色（改为粉色）
        :default-active: 默认激活的菜单项（根据当前路由路径匹配）
        router: 启用路由模式，点击菜单项时自动跳转
      -->
      <el-menu active-text-color="#FF69B4" :default-active="this.$router.currentRoute.path" router>
          <!-- 遍历菜单列表，动态生成菜单项 -->
          <template v-for="(item, index) in menuList">
            <el-menu-item :key="index" :index="item.path">
                <!-- 菜单图标 -->
                <i :class="item.icon" style="font-size: 26px;"></i> 
                <!-- 菜单标题 -->
                <span slot="title"> {{ item.name }}</span>
            </el-menu-item>
          </template>
      </el-menu>
  </el-aside>
</template>

<style>
/* 激活状态的菜单项图标颜色（改为粉色） */
.el-menu-item .is-active i {
  color: #FF69B4;
}
</style>

<script>
    export default {
      // 接收父组件传递的菜单列表数据
      props: {
          menuList: []   // 菜单列表，包含菜单项的名称、路径、图标等信息
      },
      
      // 组件挂载完成后的生命周期钩子
      mounted() {
          // 暂无额外操作
      }
    }
</script>