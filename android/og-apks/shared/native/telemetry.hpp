#pragma once
#include <array>
#include <cstddef>
#include <cstdint>
namespace yoro::telemetry {
enum class EventKind : uint8_t { ActivityStart, ActivityResume, ActivityPause, ActivityStop, WindowReady, LowMemory, ConfigurationChanged, ActivityDestroy };
struct Event { uint64_t monotonic_ns; EventKind kind; };
class LocalDiagnostics final {
public:
    static constexpr size_t Capacity = 256;
    void set_user_opt_in(bool enabled) noexcept;
    bool enabled() const noexcept;
    void record(EventKind kind, uint64_t monotonic_ns) noexcept;
    size_t snapshot(Event* destination, size_t capacity) const noexcept;
    void clear() noexcept;
private:
    std::array<Event, Capacity> events_{};
    size_t next_{0};
    size_t count_{0};
    bool enabled_{false};
};
uint64_t monotonic_time_ns() noexcept;
} // namespace yoro::telemetry
