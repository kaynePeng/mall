<script setup lang="ts">
import { onLaunch, onShow, onHide } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'

onLaunch(() => {
  const user = useUserStore()
  user.restore()
  // 冷启动先把购物车读出来，tabBar 角标才能立刻正确
  const cart = useCartStore()
  if (user.isLogin) {
    cart.load().catch(() => void 0)
  } else {
    cart.loadLocal()
  }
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
