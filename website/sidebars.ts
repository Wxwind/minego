import type {SidebarsConfig} from '@docusaurus/plugin-content-docs';

const sidebars: SidebarsConfig = {
  guide: [
    'intro',
    {type: 'category', label: '快速入门', collapsed: false, items: ['installation', 'getting-started']},
    {type: 'category', label: '核心概念', collapsed: false, items: ['screen', 'reactivity', 'flow', 'layout', 'theme', 'nodes']},
    {
      type: 'category', label: '组件参考', collapsed: false,
      items: [
        'components',
        'components/containers',
        'components/display',
        'components/actions',
        'components/inputs',
        'components/pickers',
        'components/navigation',
        'components/data',
        'components/feedback',
      ],
    },
    {type: 'category', label: '动画与过渡', collapsed: false, items: ['motion', 'transitions', 'timeline']},
    {type: 'category', label: '实战示例', items: ['widgets', 'lists', 'layers']},
    {type: 'category', label: 'API 与常见问题', items: ['api', 'faq']},
  ],
};
export default sidebars;
