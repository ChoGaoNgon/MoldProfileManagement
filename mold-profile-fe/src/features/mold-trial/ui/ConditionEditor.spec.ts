import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ConditionEditor, { type ConditionRow } from './ConditionEditor.vue'

describe('ConditionEditor', () => {
  it('thêm dòng cập nhật v-model', async () => {
    const w = mount(ConditionEditor, {
      props: { modelValue: [], 'onUpdate:modelValue': (v: unknown) => w.setProps({ modelValue: v as ConditionRow[] }) },
    })
    await w.find('[data-testid="add-condition"]').trigger('click')
    expect((w.props('modelValue') as unknown[]).length).toBe(1)
  })

  it('xóa dòng cập nhật v-model', async () => {
    const w = mount(ConditionEditor, {
      props: { modelValue: [], 'onUpdate:modelValue': (v: unknown) => w.setProps({ modelValue: v as ConditionRow[] }) },
    })
    await w.find('[data-testid="add-condition"]').trigger('click')
    await w.find('[aria-label="Xóa hiện trạng 1"]').trigger('click')
    expect((w.props('modelValue') as unknown[]).length).toBe(0)
  })

  it('rỗng → hiện gợi ý "Chưa có hiện trạng"', () => {
    const w = mount(ConditionEditor, { props: { modelValue: [] } })
    expect(w.text()).toContain('Chưa có hiện trạng')
  })
})
