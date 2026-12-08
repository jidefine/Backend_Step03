package com.sparta.msa.ExamplePart4.memo;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class MemoController {

	private final MemoRepository memoRepository;
	private final JdbcTemplate jdbcTemplate;

	/** 앱 컨테이너가 DB 컨테이너와 연결되었는지 확인한다. */
	@GetMapping("/")
	public Map<String, Object> hello() {
		String dbVersion = jdbcTemplate.queryForObject("select version()", String.class);
		return Map.of(
				"message", "Hello Docker Compose!",
				"database", dbVersion,
				"memoCount", memoRepository.count());
	}

	/** 메모 저장 - 컨테이너를 지웠다 다시 띄워도 데이터가 남는지(볼륨) 확인할 때 사용한다. */
	@PostMapping("/api/memos")
	public Memo create(@RequestBody Map<String, String> request) {
		return memoRepository.save(new Memo(request.get("content")));
	}

	@GetMapping("/api/memos")
	public List<Memo> list() {
		return memoRepository.findAll();
	}
}
