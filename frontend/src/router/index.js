import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import GraphRAG from '../views/GraphRAG.vue'
import AdminLayout from '../views/admin/AdminLayout.vue'
import Dashboard from '../views/admin/Dashboard.vue'
import KgManager from '../views/admin/KgManager.vue'
import UserManager from '../views/admin/UserManager.vue'
import FeedbackManager from '../views/admin/FeedbackManager.vue'
import { normalizeRole, resolveHomeRoute } from '../utils/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      redirect: '/graphrag',
    },
    {
      path: '/login',
      name: 'login',
      component: Login,
    },
    {
      path: '/graphrag',
      name: 'graphrag',
      component: GraphRAG,
    },
    {
      path: '/admin',
      component: AdminLayout,
      redirect: '/admin/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'admin-dashboard',
          component: Dashboard,
        },
        {
          path: 'kg-manager',
          name: 'admin-kg-manager',
          component: KgManager,
        },
        {
          path: 'users',
          name: 'admin-users',
          component: UserManager,
        },
        {
          path: 'feedback',
          name: 'admin-feedback',
          component: FeedbackManager,
        },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  const role = normalizeRole(localStorage.getItem('role'))
  const isAdminRoute = to.path.startsWith('/admin')

  if (to.path !== '/login' && !token) {
    return '/login'
  }

  if (to.path === '/login' && token) {
    return resolveHomeRoute(role)
  }

  if (isAdminRoute && role !== 'ADMIN') {
    return '/graphrag'
  }

  return true
})

export default router
