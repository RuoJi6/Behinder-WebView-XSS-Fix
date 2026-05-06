# Behinder WebView XSS Fix (Issue #313)

针对冰蝎（Behinder）客户端 [Issue #313](https://github.com/rebeyond/Behinder/issues/313) 的非官方修复方案。

## 漏洞简介

冰蝎 v3.x / v4.x 客户端在 `MainWindowController` 中将服务端返回的 `basicInfo` 字段（HTML 格式）直接传入 JavaFX `WebView.loadContent()` 渲染，未做任何过滤。

虽然 v4.1 调用了 `setJavaScriptEnabled(false)` 禁用 JavaScript，但 JavaFX WebView（基于 WebKit 606.1）的 HTML/CSS 解析器仍会自动加载 `<img>`、`<link>`、`<iframe>`、`<object>`、`<embed>`、`file://` UNC 等外部资源。

恶意 WebShell 服务端（蜜罐）可借此实现 **0-click** 攻击：
- 出站 HTTP 请求 → 泄露真实 IP、User-Agent、语言
- `file://host/path` 触发 SMB 连接 → Windows 自动 NTLM 认证 → 泄露 NetNTLMv2 哈希（可离线破解）

详见原 issue。

## 影响范围

- **冰蝎 v4.1**：受影响（`MainWindowController.java:192`）
- **冰蝎 v3.0 Beta 11**：受影响（`MainWindowController.java:140`），且未禁用 JavaScript，攻击面更大

## 修复方式

采用 **Javassist 字节码插桩** 方式，对原 jar 中的 `MainWindowController` 内部类做最小化补丁。

### 核心逻辑

在 `webengine.loadContent(basicInfoStr)` 调用前注入：

```java
basicInfoStr = (basicInfoStr == null) ? "" : basicInfoStr.replaceAll("<[^>]*>", "");
webengine.loadContent(basicInfoStr);
```

`<[^>]*>` 正则会剥离所有 HTML 标签，使 WebView 拿到的内容退化为纯文本，从根本上消除：

- 外部资源加载（`<img>/<link>/<iframe>/<object>/<embed>/<meta>/<style>`）
- JS 执行（`<script>` 被剥离，即使 v3.0 未禁用 JS 也无攻击面）
- `file://` UNC 路径触发的 SMB NTLM 哈希泄露
- 标签属性 (`src/href/data/background/style`) 跟随标签一起消失

> **副作用**：BasicInfo 区域的颜色/格式化（`<font>`/`<br>`）也会失效，仅显示纯文本。
> 如果你需要保留格式化效果，可基于本仓库 `patcher/Patcher.java` 修改正则为标签白名单方案：
> ```java
> $1.replaceAll("(?is)<\\s*(?!/?(?:br|font|b|i|u|span|p|div|h[1-6]|pre|code)\\b)[^>]*>", "")
>    .replaceAll("(?is)\\s+(?:src|href|data|background|xlink:href|action|formaction|poster|srcset|cite|style)\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)", "")
> ```

## 仓库结构

```
.
├── README.md
├── patcher/
│   └── Patcher.java                # 一次性修补程序（依赖 Javassist）
└── decompiled/
    ├── v4.1/
    │   └── MainWindowController.java   # 修复后的反编译产物（CFR）
    └── v3.0_Beta_11/
        └── MainWindowController.java   # 修复后的反编译产物（CFR）
```

## 修复产物

完整修复后的 jar 包通过 **GitHub Releases** 下发：

- `Behinder_v4.1_fixed.jar`
- `Behinder_v3.0_Beta_11_fixed.jar`
- `Behinder_v4.1_fixed.zip` / `Behinder_v3.0_Beta_11_fixed.zip`（含完整插件目录）

请在 [Releases](../../releases) 页下载。

## 复现修补

```bash
# 1. 准备依赖
# - JDK 11+
# - cfr-0.152.jar（反编译验证用）
# - javassist-3.27.0-GA.jar（冰蝎 v4.1 自带：Plugins/JNDInjector/file/）

# 2. 编译修补器
javac -cp /path/to/javassist-3.27.0-GA.jar patcher/Patcher.java

# 3. 修补
java -cp patcher:/path/to/javassist-3.27.0-GA.jar \
     Patcher /path/to/Behinder.jar /path/to/Behinder.fixed.jar
```

修补器会自动定位所有 `MainWindowController*.class` 中的 `WebEngine.loadContent(String)` 调用并注入过滤逻辑。

## 验证

反编译修补后的 jar：

```bash
java -jar cfr-0.152.jar Behinder.fixed.jar --outputdir out
grep -n "loadContent\|replaceAll" out/net/rebeyond/behinder/ui/controller/MainWindowController*.java
```

预期输出包含：

```
string = string == null ? "" : string.replaceAll("<[^>]*>", "");
webEngine.loadContent(string);
```

## 免责声明

- 本项目仅作 0day 漏洞的最小化防御性补丁，**不为冰蝎工具本身的合法性背书**。
- 请仅在授权范围内使用本工具及其修补产物。
- 上游官方未修复时（截至 issue 提出时维护者已表示"不会修"），用户可使用本补丁自行加固。

## License

仅为防御目的发布，无衍生授权。原 Behinder 二进制及代码版权归原作者所有。
