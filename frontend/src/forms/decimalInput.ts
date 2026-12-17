export const DECIMAL_STEP = '0.001'

export const decimalPlacesRule = {
    pattern: /^\d+(\.\d{1,3})?$/,
    message: 'Введите число с не более чем 3 знаками после запятой',
}

const asNumber = (value: string | null | undefined) => value == null ? undefined : Number(value)

export const positiveDecimalRule = {
    type: 'number' as const,
    transform: asNumber,
    min: Number(DECIMAL_STEP),
    message: 'Укажите число больше нуля',
}

export const lossPercentRule = {
    type: 'number' as const,
    transform: asNumber,
    max: 99.999,
    message: 'Норматив ужарки должен быть меньше 100%',
}
