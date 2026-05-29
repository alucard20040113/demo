<template>
  <el-dialog
    :model-value="modelValue"
    width="560px"
    destroy-on-close
    append-to-body
    class="feedback-dialog"
    @close="emit('update:modelValue', false)"
  >
    <template #header>
      <div class="feedback-dialog__header">
        <div class="feedback-dialog__title">提交反馈</div>
        <div class="feedback-dialog__subtitle">欢迎告诉我们使用体验、问题反馈或功能建议</div>
      </div>
    </template>

    <el-form label-position="top" class="feedback-form">
      <el-form-item label="反馈类型">
        <el-select v-model="form.feedbackType" placeholder="请选择反馈类型" size="large">
          <el-option label="问题反馈" value="问题反馈" />
          <el-option label="功能建议" value="功能建议" />
          <el-option label="体验优化" value="体验优化" />
          <el-option label="其他" value="其他" />
        </el-select>
      </el-form-item>

      <el-form-item label="反馈内容">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="6"
          maxlength="1000"
          show-word-limit
          placeholder="请尽量描述清楚问题现象、建议点或使用感受"
        />
      </el-form-item>

      <el-form-item label="联系方式（可选）">
        <el-input
          v-model="form.contact"
          size="large"
          maxlength="128"
          placeholder="可填写邮箱或手机号，便于后续联系"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="feedback-dialog__footer">
        <el-button @click="emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交反馈</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { requestJson } from '../utils/request'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['update:modelValue', 'submitted'])

const submitting = ref(false)
const form = reactive({
  feedbackType: '问题反馈',
  content: '',
  contact: '',
})

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      return
    }
    resetForm()
  },
)

function resetForm() {
  form.feedbackType = '问题反馈'
  form.content = ''
  form.contact = ''
}

async function handleSubmit() {
  if (submitting.value) {
    return
  }

  if (!form.content.trim()) {
    ElMessage.warning('请先填写反馈内容')
    return
  }

  submitting.value = true
  try {
    await requestJson('/api/user/feedback', {
      method: 'POST',
      body: JSON.stringify({
        feedbackType: form.feedbackType,
        content: form.content.trim(),
        contact: form.contact.trim(),
      }),
    })
    ElMessage.success('反馈已提交，感谢你的建议')
    emit('submitted')
    emit('update:modelValue', false)
    resetForm()
  } catch (error) {
    ElMessage.error(error.message || '反馈提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.feedback-dialog :deep(.el-dialog) {
  border: 1px solid #e7ebf2;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 24px 56px rgba(27, 40, 60, 0.14);
}

.feedback-dialog :deep(.el-dialog__header) {
  margin-right: 0;
  padding: 22px 24px 10px;
}

.feedback-dialog :deep(.el-dialog__body) {
  padding: 10px 24px 14px;
}

.feedback-dialog__title {
  color: #24364c;
  font-size: 20px;
  font-weight: 800;
}

.feedback-dialog__subtitle {
  margin-top: 6px;
  color: #8a97a8;
  font-size: 13px;
}

.feedback-dialog__footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
