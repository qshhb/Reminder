<div align="center">

# Reminder

<img src="./app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="120px" style="border-radius:12px"/>

### 一款 Material 3 风格的安卓纪念日 / 倒数日管理应用

![Android](https://img.shields.io/badge/Platform-Android-green?logo=android)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue)
![Material 3](https://img.shields.io/badge/Design-Material%203-6750A4)
![License](https://img.shields.io/badge/License-GPLv3-orange)

</div>

---

## 项目简介

Reminder 是一款简洁的安卓纪念日 / 倒数日管理应用，支持倒数与正数两种模式，帮助你轻松掌握重要日期。应用完全使用 **Jetpack Compose** 构建，全面对齐 Material 3 设计标准。

本项目由 qshhb 在 [qshhb/Reminder](https://github.com/qshhb/Reminder) 继续维护；原始项目为 [lentikr/Reminder](https://github.com/lentikr/Reminder)。感谢上游作者和贡献者，具体致谢见下文。

当前应用包名为 `com.qshhb.reminder`，版本为 `3.8.2`，支持 Android 9（API 28）及以上，APK 面向 `arm64-v8a`。

新包名会被 Android 识别为独立应用，可与旧版本同时安装。迁移数据时先从旧应用导出备份，再在本应用导入；支持压缩包和旧版 JSON 格式。桌面小组件需要重新添加。

## 本分支改动

- 迁移应用命名空间、源码及测试目录到 `com.qshhb.reminder`，同步组件入口和小组件配置。
- 修复 **R01**：覆盖恢复采用事务批量替换，提交后按最终记录清理背景图，保留恢复的图片。
- 修复 **R02**：新增、修改和恢复提醒后统一同步闹钟、日历及通知；使用实际入库 ID，按旧配置取消闹钟，接收旧广播时检查最新通知开关。
- 应用更新检查和仓库入口指向本仓库，GitHub 工作流由维护者手动触发。
- 日历新建事件使用当前项目标记，查询和删除继续兼容旧标记；隐藏 API 模块命名空间统一为 `com.qshhb.hiddenapi`。
- 在倒数、正数或生日页面连续点击顶部 `Reminder` 标记 10 次，进入同主题的隐藏页面，原样显示编码字符串及末尾的 `=` 提示。

改动记录见 [CHANGELOG.md](CHANGELOG.md)，架构、修复说明和已知问题见[代码分析报告](docs/代码分析报告.md)，构建与发布方法见[开发与发布](docs/开发与发布.md)。

## 功能概览

### ✨ 分支新增特性

- **界面焕然一新：** 全新的视觉设计与流畅动画；可自由定制每条提醒的颜色、图标和背景，模糊与液态玻璃质感效果更加通透真实，还能统一显示所有事件、滚动时自动收起底栏，大屏和横屏下显示效果也更好
- **日历与黄历：** 首页右滑即可打开日历视图，月视图同步显示农历、节气与节日，并自动同步在线节假日，放假与补班一眼可见；点选日期可查看当天宜忌与提醒、直接新建提醒，还提供老黄历详情与择日页面，宜忌、值神等术语点开即有白话解释
- **应用锁：** 支持手势密码和指纹、面部解锁，离开应用再回来需要验证，并提供禁止截屏录屏设置
- **保险柜私密空间：** 为私密提醒设置独立密码，首页下拉即可进入；柜内禁止截屏录屏、锁屏自动重新上锁，验证后可将提醒移回。通知和备份的隐私边界见[已知问题](docs/代码分析报告.md#已知问题)
- **区间事件：** 倒数日可设置结束时间形成时间区间，按「还有 x 天 → 就是今天 → 第 x 天 → 已过 x 天」四个阶段展示，小组件与通知同步显示，适合假期、项目周期等场景
- **日期计算器：** 支持日期推算与日期间隔两种模式，公历农历双历显示、快捷天数按钮，计算结果一键就能存成提醒
- **回收站：** 删除的事项先移入回收站，可搜索、多选批量还原或彻底删除，还能设置自动清理周期，误删也能轻松找回
- **提醒管理：** 支持公农历生日提醒，自动显示生肖、星座和年龄；支持手机重启后的提醒重建和系统日历同步，可在“提醒管理”里集中查看和修改配置
- **本地与云端备份：** 支持本地与 WebDAV 备份、图片和字体打包、可选应用内加密，以及换机后的备份恢复
- **桌面小组件：** 提供多种尺寸的桌面小组件，文字大小自动调整，支持按标签筛选与双列布局，2x2 小组件自适应桌面比例并可个性化外观，重要日子一眼可见
- **分享与记录：** 可以把提醒做成精美图片卡片保存或分享给朋友，支持光栅玻璃质感的个性化背景；详情页翻一翻卡片就能查看备注
- **通知新玩法：** 多种通知样式可选：普通通知、实时提醒，小米手机还支持灵动岛
- **更多细节：** 自定义启动页、权限管理与联网控制、预测性返回手势、应用内检查更新、多标签整理与高级搜索，以及大量体验细节优化

### 📌 原有基础功能

- **倒数日与正数日：** 倒数日提醒生日、纪念日等未来事件；正数日记录"来到世界的第 N 天"；支持农历并可选自动换算下一个农历日期
- **分组与置顶：** 为每个提醒设置分类快速整理，重要提醒置顶显示
- **重复周期：** 支持设置重复周期（x 天、x 周、x 月、x 年）
- **分享与导出：** 以图片形式保存或分享纪念日
- **外观设置：** 自动 / 浅色 / 深色三种主题模式；深色模式下可启用纯黑主题适配 AMOLED；卡片化与列表两种布局

## 开源致谢

Reminder 的实现受益于以下上游项目与开源组件，感谢所有贡献者：

- ybhgl：本分支直接上游的作者，感谢其功能开发与维护贡献；
- [lentikr/Reminder](https://github.com/lentikr/Reminder)：上游原始项目；
- [Tyme](https://github.com/6tail/tyme4kt)：强大的公农历 / 干支 / 星座换算日历工具库；
- [Accompanist](https://github.com/google/accompanist)：权限申请与分页指示组件；
- [Capturable](https://github.com/PatilShreyas/Capturable)：Compose 界面截图分享；
- [compose-m3-picker](https://github.com/Seo-4d696b75/compose-m3-picker)：Material 3 风格滚轮选择器；
- [HyperNotification](https://github.com/xzakota/HyperNotification)：小米超级岛通知适配；
- [InstallerX Revived](https://github.com/wxxsfxyzm/InstallerX-Revived)：小米超级岛通知实现参考；
- [Shizuku](https://github.com/RikkaApps/Shizuku-API)：高级系统通知能力支持；
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)：Compose 液态玻璃效果支持。

## 许可证与第三方声明

Reminder 主体代码以 [GNU General Public License v3](LICENSE) 发布。任何二次分发或衍生作品须遵循 GPLv3 条款同样开源。

第三方库不因本项目的 GPLv3 而自动转为 GPLv3，各自遵循其原始许可证（主要为 Apache License 2.0 与 MIT）。完整的依赖清单、版本号、许可证类型及项目链接，请查看应用内 **设置 → 关于 → 开放源代码许可** 页面。

## 软件界面预览

<table align="center">
  <tr>
    <td><img src="./screenshots/home.jpg" width="200" alt="主界面"></td>
    <td><img src="./screenshots/edit.jpg" width="200" alt="新建和编辑提醒"></td>
    <td><img src="./screenshots/settings.jpg" width="200" alt="设置页面"></td>
    <td><img src="./screenshots/search.jpg" width="200" alt="搜索页面"></td>
  </tr>
</table>

<table align="center">
  <tr>
    <td><img src="./screenshots/share.jpg" width="200" alt="分享页面"></td>
    <td><img src="./screenshots/backup.jpg" width="200" alt="备份页面"></td>
    <td><img src="./screenshots/tag.jpg" width="200" alt="标签页面"></td>
    <td><img src="./screenshots/notification.jpg" width="200" alt="通知页面"></td>
  </tr>
</table>

<p align="center">
  <img src="./screenshots/share.png" width="300" alt="分享卡片效果">
</p>

## 反馈与贡献

欢迎在本仓库的 [Issues](https://github.com/qshhb/Reminder/issues) 中提交 bug 反馈或功能建议，也欢迎通过 Pull Request 参与改进。提交时请说明复现步骤、Android 版本及提醒配置。

## 免责声明

本项目 fork 自开源项目并仅供学习、研究和个人使用。使用本项目进行日程提醒、日历同步、WebDAV 云端备份等功能时，请自行妥善保管账号凭据与备份数据，并遵守当地法律法规及相关服务的使用条款。项目维护者不对数据丢失、第三方服务可用性或因使用本项目产生的任何后果承担责任。
