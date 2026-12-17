import axios from 'axios'

// Наш ErrorHandler на бэкенде присылает {"error": "понятный текст"}.
// Стандартный ответ Spring об ошибке тоже содержит поле error
// ("Internal Server Error", "Not Found"), но вместе с timestamp и status.
interface ErrorBody {
    error?: string
    timestamp?: string
}

// Достаёт понятный пользователю текст ошибки из ответа сервера.
export function getErrorMessage(error: unknown, fallback: string): string {
    if (!axios.isAxiosError<ErrorBody>(error)) {
        return fallback
    }
    if (!error.response) {
        return 'Нет связи с сервером'
    }

    const { status, data } = error.response
    // Текст от нашего ErrorHandler показываем как есть, английский текст Spring — нет.
    if (data?.error && !data.timestamp) {
        return data.error
    }
    if (status === 403) {
        return 'Недостаточно прав для этого действия'
    }
    if (status >= 500) {
        return `${fallback}: ошибка на сервере`
    }
    return fallback
}
