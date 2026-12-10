#!/usr/bin/env node
/**
 * 从 Web 仓 (/home/luyan/projects/ai/DontStarve) 导出数据与图片到 Android assets。
 *
 * 用法：
 *   node tools/export_data.mjs <web仓根目录>
 *
 * 产物（一次性生成并入库，构建不依赖本脚本）：
 *   app/src/main/assets/dst_data.json   菜谱与食材数据
 *   app/src/main/assets/img/*.png       物品图标（{id}.png + stat 图标）
 */
import { readFileSync, writeFileSync, mkdirSync, copyFileSync, readdirSync, rmSync } from 'node:fs';
import { join, dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = dirname(dirname(fileURLToPath(import.meta.url)));
const OUT_JSON = join(ROOT, 'app', 'src', 'main', 'assets', 'dst_data.json');
const OUT_IMG = join(ROOT, 'app', 'src', 'main', 'assets', 'img');

const webRoot = process.argv[2];
if (!webRoot) {
  console.error('用法: node tools/export_data.mjs <web仓根目录>');
  process.exit(1);
}
const srcData = join(resolve(webRoot), 'data.js');
const srcImg = join(resolve(webRoot), 'assets', 'img');

// data.js 形如 `window.DST_DATA = {...};`，去掉前后缀即合法 JSON
const raw = readFileSync(srcData, 'utf8');
const jsonText = raw.replace(/^\s*\/\/[^\n]*\n/, '').replace(/^window\.DST_DATA\s*=\s*/, '').replace(/;\s*$/, '');
let data;
try {
  data = JSON.parse(jsonText);
} catch (e) {
  console.error('data.js 解析为 JSON 失败：', e.message);
  process.exit(1);
}

// 完整性断言：与 web 仓 README 的约定一致
const { meta, foods, ingredients } = data;
if (foods.length !== meta.recipeCount) {
  console.error(`foods 数量 ${foods.length} 与 meta.recipeCount ${meta.recipeCount} 不一致`);
  process.exit(1);
}
if (ingredients.length !== meta.ingredientCount) {
  console.error(`ingredients 数量 ${ingredients.length} 与 meta.ingredientCount ${meta.ingredientCount} 不一致`);
  process.exit(1);
}
for (const f of foods) {
  for (const key of ['id', 'name', 'en', 'test', 'lua', 'priority', 'weight', 'health', 'sanity', 'cooktime']) {
    if (f[key] === undefined) {
      console.error(`菜谱 ${f.id ?? '?'} 缺少字段 ${key}`);
      process.exit(1);
    }
  }
}

mkdirSync(dirname(OUT_JSON), { recursive: true });
writeFileSync(OUT_JSON, JSON.stringify(data));
console.log(`dst_data.json：${foods.length} 道菜 / ${ingredients.length} 种食材 → ${OUT_JSON}`);

// 图片整体重拷（保持与 web 仓同步，先清空避免残留旧图）
rmSync(OUT_IMG, { recursive: true, force: true });
mkdirSync(OUT_IMG, { recursive: true });
const files = readdirSync(srcImg).filter((f) => f.endsWith('.png'));
for (const f of files) copyFileSync(join(srcImg, f), join(OUT_IMG, f));
console.log(`img/：${files.length} 张 PNG → ${OUT_IMG}`);
