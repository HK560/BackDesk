# App Freeze（Shizuku）可行性验证记录

> 状态：**模拟器验证完成，真机待复核**
> 目标设备：PICO Space Pro / PICO OS 6.3（Android 16）
> 验证日期：2026-12-08
> 相关代码：`app/src/debug/AndroidManifest.xml`、`app/src/debug/java/com/elbadaernu/vr/backdesk/debug/ShizukuPocReceiver.kt`
> 真机调试清单：[`tasks/freeze-real-device-checklist.md`](../tasks/freeze-real-device-checklist.md)

---

## 1. 结论摘要

| 方案 | 结论 | 说明 |
| :--- | :--- | :--- |
| **Shizuku** | **可行（模拟器已跑通）** | BackDesk 通过 Shizuku 拿到 shell 身份，成功冻结/解冻用户应用与系统应用 |
| **Device Owner** | **模拟器不可行** | `dpm set-device-owner` 被 PICO framework 禁用 |
| 普通 Device Admin | 不可行 | 没有 `setApplicationHidden` 权限，必须 Device Owner / Profile Owner |
| Root | 不可行（模拟器无 su） | PICO 消费版通常不提供 root；真机需确认 |
| BackDesk 现有 Hide | 可行但非真冻结 | 只影响 BackDesk 内部列表，不影响 PICO 桌面/后台 |

**最终判断：**

- 在 PICO 消费版系统上，第三方应用实现“真冻结”的唯一可行通道是 **Shizuku**。
- Shizuku 的代价是：**重启后 server 不会自动启动；已冻结的应用会保持 disabled 状态，必须先重新启动 Shizuku 才能从 BackDesk 解冻。**
- Device Owner 在模拟器上已被 framework 层直接禁用；真机需要再复核一次，但预计同样不可用。

---

## 2. 验证环境

```text
设备：PICO_6.3 模拟器
型号：swan_x86_64
系统：PICO OS 6.3.0
Android：16（SDK 36）
ABI：x86_64
Shizuku：13.6.0.r1086.2650830c
BackDesk：0.1.0 debug
构建 JDK：21（`C:\Users\HK560\.jdks\jbr-21.0.11`）
```

> 构建注意：本机默认 JDK 25 会导致 AGP 构建失败。必须使用 JDK 21：
>
> ```bash
> gradlew.bat :app:assembleDebug \
>   -Dorg.gradle.java.home=C:\Users\HK560\.jdks\jbr-21.0.11
> ```

---

## 3. 冻结原理

Android 的“冻结”本质是停用应用：

```bash
pm disable-user --user 0 <package>
```

对应系统状态：

```text
enabled=3   # PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
```

解冻：

```bash
pm enable <package>
# 或更严谨地恢复 Manifest 默认状态：
# pm default-state <package>
```

`setApplicationEnabledSetting` 依赖 `android.permission.CHANGE_COMPONENT_ENABLED_STATE`，保护级别为：

```text
signature|privileged|role
```

普通应用无法获得，`adb shell pm grant` 也授不了。因此必须借助以下任一通道：

1. Root
2. **Shizuku（ADB shell 身份，uid 2000）**
3. Device Owner / Profile Owner（`setApplicationHidden` / `setPackagesSuspended`）

---

## 4. Shizuku 验证记录

### 4.1 启动 Shizuku server（13.6.0）

Shizuku 13.6.0 已移除旧的 `start.sh`，新方式是直接执行 APK 安装目录内的 `libshizuku.so`。

```bash
APK=$(pm path moe.shizuku.privileged.api | cut -d: -f2)
LIBDIR=$(dirname "$APK")/lib/$(getprop ro.product.cpu.abi)
nohup "$LIBDIR/libshizuku.so" >/dev/null 2>&1 &
```

实测：

```text
shell  6340  shizuku_server
```

server 身份为 **uid 2000 (shell)**。

> 真机上请优先使用 Shizuku App 内 “View command” 显示的完整命令；Shizuku 更新后 APK 路径会变化。
> 旧教程中的 `adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh` 仅适用于 11.2.0 ~ 13.5.4。

### 4.2 BackDesk 客户端接入

需要的改动（目前仅在 debug source set）：

1. 依赖：

```kotlin
debugImplementation("dev.rikka.shizuku:api:13.1.5")
debugImplementation("dev.rikka.shizuku:aidl:13.1.5")
debugImplementation("dev.rikka.shizuku:provider:13.1.5")
```

2. 权限：

```xml
<uses-permission android:name="moe.shizuku.manager.permission.API_V23" />
```

3. **必须手动声明 ShizukuProvider**（`provider` AAR 的 Manifest 不会自动声明它）：

```xml
<provider
    android:name="rikka.shizuku.ShizukuProvider"
    android:authorities="${applicationId}.shizuku"
    android:multiprocess="false"
    android:enabled="true"
    android:exported="true"
    android:permission="android.permission.INTERACT_ACROSS_USERS_FULL" />
```

4. 关键类名：

```kotlin
import rikka.shizuku.Shizuku          // 不是 moe.shizuku.api.Shizuku
import moe.shizuku.server.IShizukuService
import moe.shizuku.server.IRemoteProcess
```

`Shizuku.newProcess(...)` 在 13.1.5 中不存在，需通过 `IShizukuService`：

```kotlin
val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
val process = service.newProcess(arrayOf("sh", "-c", command), null, null)
```

### 4.3 binder / 权限时序

实测结果：

```text
shizukuBinder=true
shizukuPermission=0
shizukuServerUid=2000
```

执行 `id`：

```text
uid=2000(shell) gid=2000(shell) ... context=u:r:shell:s0
```

**注意：** 第一次“先启动 server，再安装/授权 BackDesk”时，`checkSelfPermission()` 返回 `-1`。在以下操作后恢复正常：

1. 杀掉并重新启动 `shizuku_server`
2. 强制停止并重新启动 BackDesk 进程

根因尚未完全定位，可能是 server 侧权限缓存或 binder 投递时序。生产接入时必须处理“授权后刷新”的流程，不能假设授权立即生效。

### 4.4 冻结 / 解冻实测

用户应用 `com.example.backdesk`：

```text
pm disable-user --user 0 com.example.backdesk
→ Package com.example.backdesk new state: disabled-user
→ enabled=3

pm enable com.example.backdesk
→ enabled=1
```

系统应用 `com.android.egg`：

```text
enabled=3  →  enabled=1
```

说明 Shizuku 的 shell 身份可以冻结普通用户应用和部分系统应用。

### 4.5 冻结后的系统可见性

冻结 `com.example.backdesk` 后：

```bash
pm list packages -d | grep example.backdesk
# package:com.example.backdesk

cmd package query-activities --brief \
  -a android.intent.action.MAIN \
  -c android.intent.category.LAUNCHER | grep example.backdesk
# 无输出
```

即：系统 PackageManager 已不再暴露它的 Launcher 入口。PICO 桌面/Library 的实际 UI 刷新需要在真机上再确认。

### 4.6 服务失效 / 重启行为

手动 kill `shizuku_server` 后：

```text
shizukuBinder=false
RESULT: Shizuku binder 不可用
```

此时 BackDesk 无法解冻，`com.example.backdesk` 仍保持：

```text
enabled=3
```

重新启动 server + 重启 BackDesk 进程后，解冻恢复。

**这是 Shizuku 方案最重要的产品风险：**

> 应用被冻结后，如果 Shizuku 服务没有启动，用户无法从 BackDesk 解冻。  
> 每次重启后，用户必须先通过 USB ADB（或可用的无线调试）重新启动 Shizuku。

### 4.7 PICO 无线调试情况

模拟器实测：

```text
cmd adb is-wifi-supported
# true

cmd package query-activities --brief -a android.settings.WIRELESS_DEBUGGING_SETTINGS
# No activities found

cmd package query-activities --brief -a android.settings.ADB_WIFI_SETTINGS
# No activities found
```

Settings 中只找到：

```text
com.android.settings/.development.qstile.DevelopmentTiles$WirelessDebugging
```

没有 `WirelessDebuggingActivity`。也就是说，模拟器镜像很可能裁剪了“无线调试”设置页。真机需确认；如果真机也没有，Shizuku 只能通过 USB ADB 启动。

### 4.8 模拟器上的 Shizuku App 崩溃

在 x86_64 模拟器上，Shizuku App 进程会崩溃：

```text
java.lang.UnsatisfiedLinkError:
dlopen failed: ".../SpatialRuntimeService.apk!/lib/arm64-v8a/libspatial_client.so"
is for EM_AARCH64 (183) instead of EM_X86_64 (62)
```

这是 PICO 模拟器镜像的 Spatial runtime ABI 问题，不影响 `shizuku_server`（它是独立的 shell 进程）。真机 arm64 需要单独验证 Shizuku App 的 UI 是否正常。

---

## 5. Device Owner 验证记录

模拟器状态：

```text
用户：仅 user 0
账号：0
device owner：无
```

执行：

```bash
dpm set-device-owner \
  com.elbadaernu.vr.backdesk/.debug.PocDeviceAdminReceiver
```

报错：

```text
java.lang.IllegalStateException: Device owner setting is disabled by system property
    at com.android.server.devicepolicy.DevicePolicyManagerService
        .enforceCanSetDeviceOwnerLocked(DevicePolicyManagerService.java:11185)
```

`dpm list-owners` 仍然返回：

```text
no owners
```

> 验证用的 `PocDeviceAdminReceiver` 是临时 debug 组件，验证后已从当前工作区移除。
> 真机复核时按 [`tasks/freeze-real-device-checklist.md`](../tasks/freeze-real-device-checklist.md) 附录 A 重新添加。

### 结论

- 这不是“账号没清干净”或“参数不对”，而是 **PICO framework 层禁用了 Device Owner 设置**。
- 普通 Device Admin 不能替代：`DevicePolicyManager.setApplicationHidden` 要求 device owner / profile owner。
- 小黑屋的“设备管理员模式”实际是通过 `dpm set-device-owner` 成为 Device Owner，不是普通设备管理员。
- PICO 企业版 MDM（`com.picoxr.tobmdm`）是独立的签名/企业通道，BackDesk 无法直接使用。

**真机复核建议：**

```bash
adb shell dpm set-device-owner \
  com.elbadaernu.vr.backdesk/.debug.PocDeviceAdminReceiver
```

如果真机同样报 `Device owner setting is disabled by system property`，则 Device Owner 路线彻底排除。

---

## 6. 当前 POC 代码说明

> POC 仅存在于 debug source set，release 构建不包含 Shizuku 依赖、权限、Provider 或接收器。

| 文件 | 作用 |
| :--- | :--- |
| `app/build.gradle.kts` | `debugImplementation` 引入 Shizuku api/aidl/provider |
| `app/src/debug/AndroidManifest.xml` | Shizuku 权限、Provider、POC 广播接收器 |
| `app/src/debug/java/.../ShizukuPocReceiver.kt` | 通过广播触发 freeze/unfreeze/state/id |

触发方式：

```bash
adb shell am broadcast \
  -n com.elbadaernu.vr.backdesk/.debug.ShizukuPocReceiver \
  --es action freeze \
  --es package com.example.backdesk
```

动作：

```text
freeze     pm disable-user --user 0 <package>
unfreeze   pm enable <package>
state      dumpsys package <package>
id         id
```

日志：

```bash
adb shell logcat -d -s ShizukuPoc:*
adb shell cat /sdcard/Android/data/com.elbadaernu.vr.backdesk/files/shizuku_poc.log
```

注意：

- Android O+ 对隐式 Manifest broadcast 有限制，POC 必须使用 `-n` 显式指定组件。
- POC 接收器是 `exported=true` 且无权限保护，**仅用于 debug 验证，不能进入 release**。
- POC 使用 `pm` 命令拼接包名，生产实现必须校验包名，或改用 binder API / 预定义命令。

---

## 7. 生产化设计草案

### 7.1 模块边界

```text
core-launcher
  freeze/
    FreezeController.kt        # 零 PICO 依赖的接口
    FreezeResult.kt            # 强类型结果
    FreezeState.kt

app
  platform/
    ShizukuFreezeController.kt # Shizuku 实现
    ShizukuCapability.kt       # 未安装 / 未启动 / 未授权 / 可用
```

### 7.2 接口草案

```kotlin
interface FreezeController {
    suspend fun freeze(packageName: String): FreezeResult
    suspend fun unfreeze(packageName: String): FreezeResult
    suspend fun isFrozen(packageName: String): Boolean
}

sealed interface FreezeResult {
    data object Success : FreezeResult
    data class Failed(val reason: FreezeError) : FreezeResult
    data class Unavailable(val reason: FreezeUnavailableReason) : FreezeResult
}
```

### 7.3 Shizuku 实现

第一版建议继续使用 `IShizukuService.newProcess`：

```kotlin
val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
val process = service.newProcess(
    arrayOf("pm", "disable-user", "--user", "0", packageName),
    null,
    null
)
```

后续如果追求性能/稳定性，可引入 AOSP `IPackageManager.aidl`，通过 `ShizukuBinderWrapper` 调用：

```kotlin
pm.setApplicationEnabledSetting(
    packageName,
    PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
    0,
    userId,
    "backdesk"
)
```

> 注意：`dev.rikka.shizuku:aidl` 只包含 `moe.shizuku.server.*`，不包含 `android.content.pm.IPackageManager`；如需该接口，必须自行引入 AOSP AIDL。

解冻建议使用 `COMPONENT_ENABLED_STATE_DEFAULT`，而不是 `ENABLED`：

```bash
pm default-state <package>
```

避免覆盖应用 Manifest 原本的默认状态。

### 7.4 目录扫描必须改

当前 `AndroidAppCatalogDataSource` 使用：

```kotlin
getInstalledPackages(PackageManager.GET_ACTIVITIES)
```

没有 `MATCH_DISABLED_COMPONENTS`。一旦应用被冻结，它会从 BackDesk 的 `All Packages` 中消失，用户就失去解冻入口。

需要增加：

```kotlin
PackageManager.MATCH_DISABLED_COMPONENTS or
PackageManager.MATCH_UNINSTALLED_PACKAGES
```

并在领域模型中增加：

```kotlin
val isFrozen: Boolean
val enabledState: AppEnabledState
```

### 7.5 UI / UX

- 侧边栏新增 `Frozen` 分区，或 `AllPackages` 增加 `Frozen` 过滤器。
- 卡片显示雪花徽标。
- `AppActionMenu` 增加 `Freeze` / `Unfreeze`。
- 点击冻结应用：先解冻，再启动。
- `UiNotice.AppFrozen` + Snackbar Undo。
- Shizuku 不可用时：
  - 禁用冻结按钮
  - 显示“Shizuku 未运行”状态
  - 提供启动命令/安装引导
  - 提供“恢复全部”说明

### 7.6 安全策略

必须硬编码 denylist，至少包括：

```text
com.elbadaernu.vr.backdesk       # BackDesk 自身
com.picoxr.launcher              # PICO 桌面
com.picoxr.systemui              # PICO 系统 UI
com.picovr.settings              # 设置
com.android.systemui
com.android.settings
PICO 输入法 / VR runtime / 商店 / 账号 / 更新服务
```

要求：

- 系统应用二次确认。
- 冻结前记录原始 enabled 状态，避免把“系统本来就 disabled”的应用误标为 BackDesk 冻结。
- 提供全局“解冻全部”入口。
- 提供 ADB 恢复命令说明。

### 7.7 测试策略

- Fake `FreezeController` + ViewModel 单测：
  - freeze 成功/失败
  - 权限未授予
  - Shizuku 未启动
  - 解冻后恢复启动
  - Undo
- 模拟器端到端：
  - Shizuku server 启动
  - 授权
  - 冻结 `com.android.egg`
  - `dumpsys` 校验 `enabled=3`
  - 解冻校验 `enabled=1`
- 真机端到端：
  - 见 checklist

---

## 8. 已知风险 / 未验证项

| 风险 | 状态 | 说明 |
| :--- | :--- | :--- |
| 重启后 Shizuku 不自动启动 | **模拟确认** | 通过 kill server 模拟；真机真实重启待验证。冻结应用保持 disabled，无法从 BackDesk 解冻 |
| PICO 真机是否有无线调试 | **未验证** | 模拟器没有无线调试设置页；真机需确认 |
| PICO 是否会保护核心包 | **未验证** | 仅测试了 `com.android.egg`，未测试 PICO 核心应用 |
| PICO 桌面实际刷新 | **未验证** | 只验证了 PackageManager 查询；需真机看 Library/桌面 |
| Shizuku 授权弹窗在 VR 中是否可用 | **未验证** | 模拟器 Shizuku App 因 ABI 问题崩溃 |
| Device Owner 真机是否同样禁用 | **未验证** | 模拟器已确认禁用，真机需复核 |
| 冻结应用后系统更新/商店行为 | **未验证** | 可能显示“未安装”或更新失败 |
| 自动冻结（息屏/离开） | **未实现** | 建议二期，且需要前台应用判断与限流 |

---

## 9. 复现命令速查

### 启动 Shizuku server

```bash
APK=$(pm path moe.shizuku.privileged.api | cut -d: -f2)
LIBDIR=$(dirname "$APK")/lib/$(getprop ro.product.cpu.abi)
nohup "$LIBDIR/libshizuku.so" >/dev/null 2>&1 &
ps -A -o USER,PID,NAME | grep shizuku_server
```

### 安装 debug APK

```bash
pico-cli app install app/build/outputs/apk/debug/app-debug.apk --replace
# 或
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 授权（仅自动化 POC 使用）

```bash
adb shell pm grant com.elbadaernu.vr.backdesk \
  moe.shizuku.manager.permission.API_V23
```

生产环境应通过 `Shizuku.requestPermission(requestCode)` 在 Activity 中请求。

### 冻结 / 解冻

```bash
adb shell am broadcast \
  -n com.elbadaernu.vr.backdesk/.debug.ShizukuPocReceiver \
  --es action freeze --es package com.example.backdesk

adb shell am broadcast \
  -n com.elbadaernu.vr.backdesk/.debug.ShizukuPocReceiver \
  --es action unfreeze --es package com.example.backdesk
```

### 校验

```bash
adb shell dumpsys package com.example.backdesk | grep "User 0:"
adb shell pm list packages -d | grep example.backdesk
```

### 应急恢复（Shizuku 不可用时）

```bash
adb shell pm enable <package>
# 或
adb shell pm default-state <package>
```

例如恢复 PICO 桌面：

```bash
adb shell pm enable com.picoxr.launcher
```

---

## 10. 参考资料

- Shizuku 官方安装指南：<https://shizuku.rikka.app/guide/setup/>
- Shizuku API（Provider / 权限 / binder）：<https://github.com/RikkaApps/Shizuku-API>
- 小黑屋 FAQ（设备管理员模式说明）：<https://stopapp.https.gs/help.html>
- AOSP `DevicePolicyManager.setApplicationHidden`（要求 device/profile owner）
- AOSP `PackageManager.setApplicationEnabledSetting` / `COMPONENT_ENABLED_STATE_DISABLED_USER`

---

## 附录 A：关键原始日志（2026-12-08，模拟器）

### A.1 Shizuku server

```text
shell         8146 shizuku_server
u0_a93        8158 moe.shizuku.privileged.api
```

### A.2 BackDesk binder / 权限 / shell 身份

```text
I ShizukuPoc: shizukuBinder=true
I ShizukuPoc: shizukuPermission=0
I ShizukuPoc: shizukuServerUid=2000
I ShizukuPoc: command=id
I ShizukuPoc: exitCode=0
I ShizukuPoc: stdout=uid=2000(shell) gid=2000(shell) ... context=u:r:shell:s0
```

### A.3 冻结 / 解冻

```text
I ShizukuPoc: action=freeze
I ShizukuPoc: target=com.example.backdesk
I ShizukuPoc: command=pm disable-user --user 0 com.example.backdesk
I ShizukuPoc: exitCode=0
I ShizukuPoc: stdout=Package com.example.backdesk new state: disabled-user

dumpsys package com.example.backdesk:
  User 0: ... enabled=3 ...

I ShizukuPoc: action=unfreeze
I ShizukuPoc: command=pm enable com.example.backdesk
I ShizukuPoc: exitCode=0
I ShizukuPoc: stdout=Package com.example.backdesk new state: enabled

dumpsys package com.example.backdesk:
  User 0: ... enabled=1 ...
```

### A.4 kill server 后无法解冻

```text
I ShizukuPoc: action=unfreeze
I ShizukuPoc: shizukuBinder=false
I ShizukuPoc: RESULT: Shizuku binder 不可用，请先启动 shizuku_server

dumpsys package com.example.backdesk:
  User 0: ... enabled=3 ...
```

### A.5 Device Owner

```text
$ dpm set-device-owner com.elbadaernu.vr.backdesk/.debug.PocDeviceAdminReceiver
Exception occurred while executing 'set-device-owner':
java.lang.IllegalStateException: Device owner setting is disabled by system property
    at com.android.server.devicepolicy.DevicePolicyManagerService
        .enforceCanSetDeviceOwnerLocked(DevicePolicyManagerService.java:11185)

$ dpm list-owners
no owners
```

### A.6 冻结后 Launcher 入口消失

```text
$ pm list packages -d | grep example.backdesk
package:com.example.backdesk

$ cmd package query-activities --brief \
    -a android.intent.action.MAIN \
    -c android.intent.category.LAUNCHER | grep example.backdesk
# 无输出（exit code 1）
```
