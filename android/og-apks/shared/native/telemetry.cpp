#include "telemetry.hpp"
#include <time.h>
namespace yoro::telemetry {
void LocalDiagnostics::set_user_opt_in(bool enabled) noexcept {
    enabled_ = enabled;
    if (!enabled_) clear();
}
bool LocalDiagnostics::enabled() const noexcept { return enabled_; }
void LocalDiagnostics::record(EventKind kind, uint64_t monotonic_ns) noexcept {
    if (!enabled_) return;
    events_[next_] = Event{monotonic_ns, kind};
    next_ = (next_ + 1) % Capacity;
    if (count_ < Capacity) ++count_;
}
size_t LocalDiagnostics::snapshot(Event* destination, size_t capacity) const noexcept {
    if (destination == nullptr || capacity == 0 || !enabled_) return 0;
    const size_t copied = count_ < capacity ? count_ : capacity;
    const size_t oldest = (next_ + Capacity - count_) % Capacity;
    const size_t skip = count_ - copied;
    for (size_t i = 0; i < copied; ++i)
        destination[i] = events_[(oldest + skip + i) % Capacity];
    return copied;
}
void LocalDiagnostics::clear() noexcept {
    events_.fill(Event{0, EventKind::ActivityDestroy});
    next_ = 0;
    count_ = 0;
}
uint64_t monotonic_time_ns() noexcept {
    timespec value{};
    if (clock_gettime(CLOCK_MONOTONIC, &value) != 0) return 0;
    return static_cast<uint64_t>(value.tv_sec) * 1000000000ULL
         + static_cast<uint64_t>(value.tv_nsec);
}
} // namespace yoro::telemetry
