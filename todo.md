DONE Make postgres table and setup connection
--doing-compile list of products
--doing-add list of products to db
--USING leonardo ai-find a way to generate images for each product
DONE add images in bucket, reference in product table
DONE implement public api's 
get random 8-10 api fetch randomness idea:
[
    Set<Long> randomIds = new HashSet<>(); while (randomIds.size() < 10) { long id = random(minId, maxId); if (!excludeSet.contains(id)) { randomIds.add(id); } }
]
DONEadd search api
DONE add health check api
DONE add exhibit api
add error handling
add logging
add health checks, metrics
add max-pool-size to db connections
add cors
add rate limiting
cache & backup db later