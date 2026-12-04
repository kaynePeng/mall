<script setup lang="ts">
import { onLaunch, onShow, onHide } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'

onLaunch(() => {
  const user = useUserStore()
  user.restore()
  console.log('[App] launch on', process.env.UNI_PLATFORM)
})

onShow(() => {
  console.log('[App] show')
})

onHide(() => {
  console.log('[App] hide')
})
</script>

<style lang="scss">
@import '@/styles/common.scss';
</style>
