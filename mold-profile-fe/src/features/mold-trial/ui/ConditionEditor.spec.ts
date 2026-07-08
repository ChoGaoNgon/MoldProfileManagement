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

  it('mode="basic": ẩn input Mã lỗi + Nguyên nhân', async () => {
    const w = mount(ConditionEditor, { props: { modelValue: [], mode: 'basic' } })
    await w.find('[data-testid="add-condition"]').trigger('click')
    expect(w.find('input[placeholder="Mã lỗi"]').exists()).toBe(false)
    expect(w.find('textarea[placeholder="Nguyên nhân"]').exists()).toBe(false)
  })

  it('mode="ng" (mặc định): hiện input Mã lỗi + Nguyên nhân', async () => {
    const w = mount(ConditionEditor, { props: { modelValue: [] } })
    await w.find('[data-testid="add-condition"]').trigger('click')
    expect(w.find('input[placeholder="Mã lỗi"]').exists()).toBe(true)
    expect(w.find('textarea[placeholder="Nguyên nhân"]').exists()).toBe(true)
  })
})
