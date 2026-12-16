import api from './client'

export async function getEarningsTipsReport(startDate, endDate) {
    const { data } = await api.get('/api/manager/reports/earnings-tips', {
        params: { startDate, endDate },
    })
    return data
}