import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import StatusTag from '@/components/StatusTag.vue'

const global = { plugins: [PrimeVue] }

describe('StatusTag', () => {
  it('mostra o rótulo em português do estado', () => {
    const wrapper = mount(StatusTag, { props: { status: 'EM_ATENDIMENTO' }, global })
    expect(wrapper.text()).toContain('Em atendimento')
  })

  it('muda o rótulo conforme o estado', () => {
    const wrapper = mount(StatusTag, { props: { status: 'RESOLVIDO' }, global })
    expect(wrapper.text()).toContain('Resolvido')
  })
})
