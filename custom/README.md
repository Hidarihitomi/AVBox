# 定制维护

上游为 `XiaochangXu/AVBox` 的 `main`，首次补丁基线为 `4c978a19145f2346616d89d9afd456ad46bd8700`。维护参数集中在 `custom/config.env`。默认 APK 为 `1.4.0`、versionCode `47`，发布标签为 `v1.4.0`。

## 生成完整补丁

功能改动完成后，先把所有要交付的功能文件（包括新增文件）加入 index。以下命令只生成补丁，不提交。补丁必须包含从基线到定制版的完整源码差异，包括现有签名 Gradle 配置与版本参数入口；维护目录自身不要放进补丁。

```bash
mkdir -p custom/patches
git diff --cached --binary --full-index 4c978a19145f2346616d89d9afd456ad46bd8700 -- . ':!custom' ':!.github/workflows' ':!tools/custom*' > custom/patches/0001-custom.patch
git apply --stat custom/patches/0001-custom.patch
```

也可拆分为按名称字典序执行的 `0001-*.patch`、`0002-*.patch`；每份补丁必须以应用前一份后的树为基准生成。不要把旧单补丁与其拆分副本同时保留。首次同步前务必提交完整维护目录、补丁和功能源码。补丁目录为空时同步拒绝继续。

## 一键同步

GitHub Actions 选择 **Sync upstream and replay customizations**，在 `main` 上运行。`upstream_sha` 可填完整 40 位 SHA；留空时脚本只取一次上游 main 并冻结为具体 SHA。可同时选择构建、发布及新版本参数。发布新版本时必须增加 versionCode 并使用尚未存在的 `v版本号` 标签。

本地需要干净且与 origin/main 相同的 main，运行：

```bash
bash tools/custom-sync.sh <完整上游SHA>
```

脚本从当前 fork 提交创建临时 worktree，把其中的源码树切换为固定上游 SHA，再逐份 `git apply --3way --index`。以当前 fork 为唯一父提交记录新的完整快照，因此无需覆盖历史或强推。维护文件 `.github/workflows/**`、`custom/**`、`tools/custom*` 从当前 fork 保留，versionCode 入口由 `custom-version.py` 复核，版本名入口缺失则停止。成功后在 `custom-sync-<提交前12位>` 保留结果；默认不推送，也不改变本地 main。

加第二个参数 `--push` 会普通推送到 origin/main；远程 main 并发更新导致非快进时，推送失败，绝不强推。成功后本地原 main 仍保持原状，可运行 `git pull --ff-only`。临时目录默认位于仓库父目录，CI 使用 RUNNER_TEMP，也可通过 CUSTOM_TEMP_ROOT 指定。

维护范围先从临时 worktree 中清除，再从 fork 完整恢复，因此不会残留上游新增的工作流或维护文件。重复同步相同 SHA 且快照无变化时，不创建空提交，返回现有 fork commit 供后续构建；已存在且指向相同提交的结果分支可复用。空补丁仍拒绝同步。

任一补丁冲突立即停止，绝不跳过补丁，不更新 main；错误信息给出保留的 worktree 路径。CI 会上传冲突目录用于排查。人工解决并审阅后，基于新上游 SHA 重新生成完整补丁，并更新 `CUSTOM_BASE_SHA`；补丁重放不自动“记住”手工解决。`custom/upstream-sha.txt` 记录最近成功同步的 SHA。

## 独立构建发布

无需同步即可运行 **Build and release custom Android APK**，选待发布分支及 `version`、`version_code`、`tag`、`publish`。例如本次代码入库后：

```bash
gh workflow run android-signed.yml --ref main -f version=1.4.0 -f version_code=47 -f tag=v1.4.0 -f publish=true
```

工作流使用 Java 21、Python 3.10、仓库的 Gradle 9.9.1 / AGP 9.5.1 与 Android SDK 37.2。四个已有 Secrets 为 KEYSTORE_BASE64、KEYSTORE_PASSWORD、KEY_ALIAS、KEY_PASSWORD。构建前导出证书核对 SHA-256，构建后通过 apksigner 验证 APK 及同一证书，再检查实际 APK 版本。通过后上传 APK；选择发布时创建自有标签和 GitHub Release。已有标签拒绝覆盖。

`custom/release-notes.md` 仅列本次发布的 `- 模块功能`；工作流拒绝 TODO。不要加入构建、测试、签名或安装说明。工作流版本默认值需与 `custom/config.env` 一起更新；构建传入的参数优先，未传参数的本地 Gradle 版本名仍沿用已有默认值。
