package com.sparta.msa.lesson.domain.category.Service;

import com.sparta.msa.lesson.domain.category.dto.Category;
import com.sparta.msa.lesson.domain.category.repository.CategoryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CartegoryService {

  private final CategoryRepository categoryRepository;

  public List<Category> getCategory(Long categoryId) {

    com.sparta.msa.lesson.domain.category.entitiy.Category categoryParent = categoryRepository.findById(
            categoryId)
        .orElseThrow(() -> new RuntimeException("카테고리 없음"));

    List<com.sparta.msa.lesson.domain.category.entitiy.Category> categoryChild = categoryChild = categoryRepository.findByParent_Id(
        categoryParent.getId());

    List<Category.Child> childList = categoryChild.stream()
        .map((category) -> {
          return Category.Child.builder()
              .id(category.getId())
              .name(category.getName())
              .build();
        }).toList();

    Category.parent parent = Category.parent.builder()
        .id(categoryParent.getId())
        .name(categoryParent.getName())
        .child(childList)
        .build();
  }

}
