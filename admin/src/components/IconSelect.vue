<template>
  <el-popover
    v-model:visible="open"
    placement="bottom-start"
    :width="640"
    trigger="click"
    popper-class="icon-select-popper"
  >
    <template #reference>
      <div class="icon-select-trigger">
        <span class="trigger-preview">
          <el-icon v-if="previewComp && !isSvg" :size="16">
            <component :is="previewComp" />
          </el-icon>
          <svg-icon v-else-if="isSvg" :name="modelValue" style="font-size:16px" />
        </span>
        <span class="trigger-label" :class="{ placeholder: !modelValue }">
          {{ displayName || '选择图标' }}
        </span>
        <el-icon v-if="modelValue" class="trigger-clear" @click.stop="clear"><CircleClose /></el-icon>
        <el-icon class="trigger-arrow"><ArrowDown /></el-icon>
      </div>
    </template>

    <div class="icon-panel">
      <el-input
        v-model="keyword"
        placeholder="搜索图标"
        :prefix-icon="Search"
        clearable
        style="margin-bottom: 8px"
      />
      <el-tabs v-model="activeTab" class="icon-tabs">
        <el-tab-pane label="Element" name="element">
          <div class="icon-grid" v-if="filteredElementIcons.length">
            <div
              v-for="name in filteredElementIcons"
              :key="name"
              class="icon-cell"
              :class="{ active: modelValue === name }"
              @click="select(name)"
            >
              <el-icon :size="18"><component :is="ELEMENT_ICONS[name]" /></el-icon>
              <span class="cell-name">{{ name }}</span>
            </div>
          </div>
          <div v-else class="icon-empty">没有匹配的图标</div>
        </el-tab-pane>

        <el-tab-pane label="Svg" name="svg">
          <div class="icon-grid" v-if="filteredSvgIcons.length">
            <div
              v-for="id in filteredSvgIcons"
              :key="id"
              class="icon-cell"
              :class="{ active: modelValue === id }"
              @click="select(id)"
            >
              <svg-icon :name="id" style="font-size:18px" />
              <span class="cell-name">{{ id.slice(4) }}</span>
            </div>
          </div>
          <div v-else class="icon-empty">没有匹配的 SVG 图标<br /><small>把 .svg 文件放到 src/assets/icons/ 目录即可自动出现</small></div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  Search, ArrowDown, CircleClose
} from '@element-plus/icons-vue'
import { ELEMENT_ICONS, CUSTOM_SVG_MAP, resolveIcon } from '../utils/icons'
import SvgIcon from './SvgIcon.vue'

const props = defineProps({
  modelValue: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const open = ref(false)
const activeTab = ref('element')
const keyword = ref('')

// 全部 Element 图标名（一次排序）
const elementIconNames = Object.keys(ELEMENT_ICONS).sort()
// 全部自定义 SVG symbolId（一次排序，key 即数据库 icon 字段值，如 svg-rocket / svg-menu-dashboard）
const svgNames = Object.keys(CUSTOM_SVG_MAP).sort()

const filteredElementIcons = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return elementIconNames
  return elementIconNames.filter((n) => n.toLowerCase().includes(k))
})

const filteredSvgIcons = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return svgNames
  return svgNames.filter((n) => n.toLowerCase().includes(k))
})

const isSvg = computed(() => (props.modelValue || '').startsWith('svg-'))
const previewComp = computed(() => (isSvg.value ? null : resolveIcon(props.modelValue)))

const displayName = computed(() => props.modelValue || '')

const clear = () => { emit('update:modelValue', '') }

const select = (name) => {
  emit('update:modelValue', name)
  open.value = false
  keyword.value = ''
}
</script>

<style scoped>
.icon-select-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  height: 32px;
  padding: 0 10px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: pointer;
  background: #fff;
  transition: border-color .2s;
}
.icon-select-trigger:hover { border-color: #c0c4cc; }
.icon-select-trigger:focus-within { border-color: #409eff; }
.trigger-preview { width: 20px; display: inline-flex; align-items: center; justify-content: center; }
.trigger-label { flex: 1; font-size: 14px; color: #606266; }
.trigger-label.placeholder { color: #c0c4cc; }
.trigger-clear { color: #c0c4cc; cursor: pointer; }
.trigger-clear:hover { color: #909399; }
.trigger-arrow { color: #c0c4cc; }

.icon-panel { padding: 4px 4px 0; }
.icon-tabs :deep(.el-tabs__header) { margin-bottom: 8px; }
.icon-tabs :deep(.el-tabs__nav-wrap::after) { height: 1px; }

.icon-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 8px;
  /* 限高避免 popover 面板超出视口导致下面被截断（内部可滚动查看全部图标） */
  max-height: 220px;
  overflow-y: auto;
  padding-right: 4px;
}
.icon-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 8px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  cursor: pointer;
  color: #606266;
  transition: all .15s;
}
.icon-cell:hover { border-color: #c6e2ff; background: #f5f7fa; }
.icon-cell.active { border-color: #409eff; background: #ecf5ff; color: #409eff; }
.cell-name {
  font-size: 12px;
  line-height: 1.4;
  /* 图标名完整显示：过长时换行，不再用省略号截断 */
  overflow: visible;
  word-break: break-word;
}
.icon-empty { padding: 40px 0; text-align: center; color: #c0c4cc; font-size: 13px; line-height: 1.8; }
</style>
