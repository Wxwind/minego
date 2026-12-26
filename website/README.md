# MineGo UI 中文文档

使用 Node.js 20+ 和 pnpm，在 `website` 目录运行：

```sh
pnpm install --frozen-lockfile
pnpm start
```

本地访问 http://localhost:3000/ 。`pnpm typecheck` 检查 TypeScript，`pnpm build` 构建静态站点并检查文档链接，`pnpm serve` 预览产物。

文档首页为 `docs/intro.mdx`，导航顺序在 `sidebars.ts` 中配置。

正式部署时设置 `SITE_URL` 为站点源地址，`BASE_URL` 为以斜杠开头和结尾的路径，默认根路径。发布 MineGo UI 后，在 `docs/installation.md` 填入经验证的下载链接、项目 ID、版本 ID 和依赖范围，并同步首页版本。

## GitHub Pages 部署

文档地址：https://wxwind.github.io/minego/ 。将仓库 Settings → Pages → Source 设置为 GitHub Actions。main 分支中的 website/ 改动会触发 Deploy documentation 工作流，也可以从 Actions 手动执行；不需要版本 tag。
