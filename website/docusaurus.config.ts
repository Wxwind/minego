import type {Config} from '@docusaurus/types';
import type * as Preset from '@docusaurus/preset-classic';
import {themes} from 'prism-react-renderer';

const config: Config = {
  title: 'MineGo UI',
  tagline: 'Minecraft 客户端 UI 开发指南',
  favicon: 'img/logo.svg',
  url: process.env.SITE_URL || 'http://localhost:3000',
  baseUrl: process.env.BASE_URL || '/',
  trailingSlash: true,
  onBrokenLinks: 'throw',
  markdown: {hooks: {onBrokenMarkdownLinks: 'throw'}},
  i18n: {defaultLocale: 'zh-Hans', locales: ['zh-Hans']},
  presets: [['classic', {
    docs: {routeBasePath: '/', sidebarPath: './sidebars.ts'},
    blog: false,
    theme: {customCss: './src/css/custom.css'},
  } satisfies Preset.Options]],
  themeConfig: {
    colorMode: {respectPrefersColorScheme: true},
    navbar: {
      title: 'MineGo UI',
      logo: {alt: '', src: 'img/logo.svg'},
      items: [
        {to: '/getting-started', label: '快速开始', position: 'left'},
        {to: '/flow', label: '核心概念', position: 'left'},
        {to: '/components', label: '组件', position: 'left'},
        {to: '/motion', label: '动画与过渡', position: 'left'},
        {to: '/api', label: 'API 索引', position: 'left'},
        {href: 'https://github.com/Wxwind/minego', label: 'GitHub', position: 'right'},
      ],
    },
    prism: {theme: themes.github, darkTheme: themes.dracula, additionalLanguages: ['java','groovy','toml','powershell']},
  } satisfies Preset.ThemeConfig,
};
export default config;
