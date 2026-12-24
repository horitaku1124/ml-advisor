package com.github.horitaku1124.ml_advisor.entities

import jakarta.validation.constraints.NotNull
class SegmentationForm {
  @NotNull
  var query: String? = null
}
