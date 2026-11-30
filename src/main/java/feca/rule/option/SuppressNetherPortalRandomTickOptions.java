package feca.rule.option;

public enum SuppressNetherPortalRandomTickOptions {
    /// 不抑制
    FALSE,
    /// 总是抑制
    TRUE,
    /// 任何维度，y 坐标低于 128 时抑制
    BELOW_128,
    /// 任何维度，y 坐标低于 0 时抑制
    BELOW_0,
    /// 非地狱时抑制
    NOT_NETHER,
    /// 非地狱，且 y 坐标低于 128 时抑制
    NOT_NETHER_AND_BELOW_128,
    /// 非地狱，且 y 坐标低于 0 时抑制
    NOT_NETHER_AND_BELOW_0,
}
