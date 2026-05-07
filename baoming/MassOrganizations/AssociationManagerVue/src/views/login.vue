<template>
    <div class="login-container">
        <div class="login-body">
            <!-- 登录标题 -->
            <div class="login-title">大学生活动报名管理系统</div>
            <!-- 登录表单 -->
            <div class="login-form">
                <el-form :model="loginForm" :rules="rules" ref="loginForm">
                    <!-- 账号输入框 -->
                    <el-form-item prop="userName">
                        <el-input type="text" v-model="loginForm.userName" suffix-icon="iconfont icon-r-user1"
                            placeholder="请输入您的账号"></el-input>
                    </el-form-item>
                    <!-- 密码输入框 -->
                    <el-form-item prop="passWord">
                        <el-input type="password" v-model="loginForm.passWord" suffix-icon="iconfont icon-r-lock"
                            placeholder="请输入您的密码">
                        </el-input>
                    </el-form-item>
                    <el-form-item>
                        <!-- 登录按钮（改为粉色） -->
                        <el-button style="
                                margin-top: 15px;
                                width: 100%;
                                background-color: #FF69B4;
                            " @click="submitForm('loginForm')" type="primary">
                            <b style="font-size: 22px;"> 用户登录</b>
                        </el-button><br />
                        <!-- 注册按钮 -->
                        <el-button style="width: 100%; margin-top: 5px" @click="showAddWin()" :underline="false"
                            type="info">
                            <b style="font-size: 22px;"> 注册新账号</b>
                        </el-button>
                    </el-form-item>
                </el-form>
            </div>
        </div>

        <!-- 用户注册弹窗 -->
        <el-dialog title="用户注册" width="700px" :modal="false" :visible.sync="showAddFlag">
            <el-form label-width="90px" :model="usersForm">
                <!-- 第一行：用户账号 + 用户密码 -->
                <el-row :gutter="15">
                    <el-col :span="12">
                        <el-form-item label="用户账号">
                            <el-input v-model="usersForm.userName" placeholder="请输入用户账号…" autocomplete="off"></el-input>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="用户密码">
                            <el-input v-model="usersForm.passWord" type="password" placeholder="请输入用户密码…"
                                autocomplete="off"></el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <!-- 第二行：用户姓名 + 用户年龄 -->
                <el-row :gutter="15">
                    <el-col :span="12">
                        <el-form-item label="用户姓名">
                            <el-input v-model="usersForm.name" placeholder="请输入用户姓名…" autocomplete="off"></el-input>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="用户年龄">
                            <el-input v-model="usersForm.age" placeholder="请输入用户年龄…" autocomplete="off"></el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <!-- 第三行：用户性别 + 联系电话 -->
                <el-row :gutter="15">
                    <el-col :span="12">
                        <el-form-item label="用户性别">
                            <el-radio-group v-model="usersForm.gender">
                                <el-radio label="男"></el-radio>
                                <el-radio label="女"></el-radio>
                            </el-radio-group>
                        </el-form-item>
                    </el-col>
                    <el-col :span="12">
                        <el-form-item label="联系电话">
                            <el-input v-model="usersForm.phone" placeholder="请输入联系电话…" autocomplete="off"></el-input>
                        </el-form-item>
                    </el-col>
                </el-row>
                <!-- 第四行：联系地址（占满整行） -->
                <el-form-item label="联系地址">
                    <el-input rows="4" type="textarea" v-model="usersForm.address" placeholder="请输入联系地址…"
                        autocomplete="off"></el-input>
                </el-form-item>
            </el-form>
            <!-- 弹窗底部按钮 -->
            <div slot="footer" class="dialog-footer">
                <el-button @click="showAddFlag = false" style="font-size: 18px"> 取 消</el-button>
                <el-button type="primary" @click="addInfo()" style="font-size: 18px; background-color: #FF69B4; border-color: #FF69B4;"> 确 定</el-button>
            </div>
        </el-dialog>
    </div>
</template>

<style>
/* 登录页面容器 - 全屏固定定位 */
.login-container {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    right: 0;
    background-image: url("../assets/back.jpg");  /* 背景图片 */
    background-repeat: no-repeat;                 /* 背景不重复 */
    background-size: 100%;                        /* 背景缩放至100%宽度 */
}

/* 登录卡片容器 - 居中显示 */
.login-body {
    padding: 30px 40px;
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);  /* 实现水平垂直居中 */
    background-color: white;            /* 白色背景 */
    border-radius: 20px;               /* 圆角边框 */
    border: 2px solid #FF69B4;         /* 粉色边框（原蓝色改为粉色） */
    opacity: 0.9;                       /* 透明度0.9 */
}

/* 登录标题样式 */
.login-title {
    text-align: center;
    font-size: 30px;
    font-weight: bold;
    color: #FF69B4;                     /* 粉色文字（原蓝色改为粉色） */
    margin-bottom: 35px;
}
</style>

<script>
// 导入菜单初始化工具
import initMenu from "../utils/menus.js";
// 导入API接口：登录接口、注册接口
import { login, addUsers } from "../api/index.js";

export default {
    data() {
        return {
            // 注册弹窗显示标志
            showAddFlag: false,
            // 注册表单数据
            usersForm: {
                id: "",              // 用户ID（注册时自动生成）
                userName: "",       // 用户名/账号
                passWord: "",       // 密码
                name: "",           // 真实姓名
                gender: "",         // 性别
                age: "",            // 年龄
                phone: "",          // 联系电话
                address: "",        // 联系地址
                type: 2,            // 用户类型：2-普通用户
                status: 1,          // 用户状态：1-正常
            },
            // 登录表单数据
            loginForm: {
                userName: "",       // 用户名/账号
                passWord: "",       // 密码
            },
            // 表单验证规则
            rules: {
                userName: [
                    {
                        required: true,      // 必填
                        message: "用户账号必须输入",  // 错误提示
                        trigger: "blur",     // 失去焦点时触发验证
                    },
                ],
                passWord: [
                    {
                        required: true,      // 必填
                        message: "用户密码必须输入",  // 错误提示
                        trigger: "blur",     // 失去焦点时触发验证
                    },
                ],
            },
        };
    },
    methods: {
        /**
         * 显示注册弹窗
         */
        showAddWin() {
            this.showAddFlag = true;
        },

        /**
         * 登录表单提交
         * @param {string} formName - 表单名称
         */
        submitForm(formName) {
            // 触发表单验证
            this.$refs[formName].validate((valid) => {
                if (valid) {
                    // 验证通过，调用登录接口
                    login(this.loginForm)
                        .then((res) => {
                            // 保存token到Vuex状态管理
                            this.$store.commit("setToken", res.data);
                            // 保存token到sessionStorage（会话存储）
                            sessionStorage.setItem("token", res.data);
                            // 初始化菜单权限（根据用户角色动态生成菜单）
                            initMenu(this.$router, this.$store);
                            // 跳转到首页
                            this.$router.push("/index");
                        })
                } else {
                    return false;
                }
            });
        },

        /**
         * 用户注册（提交注册信息）
         */
        addInfo() {
            // 验证账号是否为空
            if (this.usersForm.userName.trim() == '') {
                this.$message({
                    message: "请填写账号",
                    type: "warning",
                });
                return;
            }
            // 验证密码是否为空
            if (this.usersForm.passWord.trim() == '') {
                this.$message({
                    message: "请填写密码",
                    type: "warning",
                });
                return;
            }
            // 验证姓名是否为空
            if (this.usersForm.name.trim() == '') {
                this.$message({
                    message: "请填写姓名",
                    type: "warning",
                });
                return;
            }
            // 验证年龄是否为空
            if (this.usersForm.age.trim() == '') {
                this.$message({
                    message: "请填写年龄",
                    type: "warning",
                });
                return;
            }
            // 验证性别是否已选择
            if (this.usersForm.gender.trim() == '') {
                this.$message({
                    message: "请选择性别",
                    type: "warning",
                });
                return;
            }
            // 验证手机号是否为空
            if (this.usersForm.phone.trim() == '') {
                this.$message({
                    message: "请填写手机号码",
                    type: "warning",
                });
                return;
            }
            // 验证地址是否为空
            if (this.usersForm.address.trim() == '') {
                this.$message({
                    message: "请填写地址",
                    type: "warning",
                });
                return;
            }

            // 调用注册接口
            addUsers(this.usersForm).then((resp) => {
                // 注册成功（code == 0 表示成功）
                if (resp.code == 0) {
                    // 弹出确认框，提示用户是否立即登录
                    this.$confirm("注册成功, 立即登陆?", "提示", {
                        confirmButtonText: "确定",
                        cancelButtonText: "取消",
                        type: "warning",
                    }).then(() => {
                        // 用户点击确定后，自动调用登录接口
                        login({
                            userName: this.usersForm.userName,
                            passWord: this.usersForm.passWord,
                        }).then((res) => {
                            // 保存token到Vuex
                            this.$store.commit("setToken", res.data);
                            // 保存token到sessionStorage
                            sessionStorage.setItem("token", res.data);
                            // 初始化菜单权限
                            initMenu(this.$router, this.$store);
                            // 跳转到首页
                            this.$router.push("/index");
                        });
                    });
                } else {
                    // 注册失败，显示错误信息
                    this.$message({
                        message: resp.msg,
                        type: "warning",
                    });
                }
            });
        },
    },
    mounted() {
        // 页面挂载后的生命周期钩子（暂无额外操作）
    }
};
</script>