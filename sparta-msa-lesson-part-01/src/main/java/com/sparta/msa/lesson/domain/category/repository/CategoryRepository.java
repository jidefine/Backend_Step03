package com.sparta.msa.lesson.domain.category.repository;

import com.sparta.msa.lesson.domain.category.entitiy.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

  List<Category> findByParent_Id(Long parentId);

}
